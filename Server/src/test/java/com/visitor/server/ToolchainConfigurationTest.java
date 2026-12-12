package com.visitor.server;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.protobuf.util.JsonFormat;
import com.visitor.game.Draft;
import com.visitor.protocol.Types;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.lang3.function.TriConsumer;
import org.junit.Test;

import javax.servlet.annotation.WebListener;
import javax.servlet.annotation.WebServlet;
import javax.websocket.server.ServerEndpoint;
import java.io.DataInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

/**
 * Runtime & bytecode regression tests for OMEN-INFRA-001 toolchain modernization:
 * confirms Java 11 bytecode compatibility with Jetty 9.4.36 / ASM 9.0, modern
 * GameServer queue map types, Protobuf/Gson/Commons-Lang3 runtime interoperability,
 * and intact servlet/WebSocket endpoint annotations.
 */
public class ToolchainConfigurationTest {

    @Test
    public void compiledClassesTargetJava11BytecodeCompatibleWithJettyAsm90() throws Exception {
        Class<?>[] probeClasses = {
                GameServer.class,
                Draft.class,
                HealthServlet.class,
                Types.CardP.class
        };
        for (Class<?> clazz : probeClasses) {
            String resource = "/" + clazz.getName().replace('.', '/') + ".class";
            try (InputStream in = clazz.getResourceAsStream(resource)) {
                assertNotNull("Missing class bytecode resource for " + clazz.getName(), in);
                DataInputStream data = new DataInputStream(in);
                int magic = data.readInt();
                data.readUnsignedShort(); // minor
                int major = data.readUnsignedShort();
                assertEquals("Invalid classfile magic for " + clazz.getName(), 0xCAFEBABE, magic);
                assertEquals("Expected Java 11 bytecode (major 55) for " + clazz.getName(), 55, major);
                assertTrue("Bytecode major version must stay <= 60 (Java 16 / ASM 9.0 limit)", major <= 60);
            }
        }
    }

    @Test
    public void gameServerDraftQueuesUseStandardLinkedHashMapNotDeprecatedWrapper() {
        GameServer server = new GameServer(0L);
        assertEquals(LinkedHashMap.class, server.P2DraftGameQueue.getClass());
        assertEquals(LinkedHashMap.class, server.P2Bo3DraftGameQueue.getClass());
    }

    @Test
    public void draftCardClassesInitializeAsUnmodifiableListUnderJava11Release() {
        List<String> cards = Draft.cardClasses;
        assertFalse("Draft.cardClasses must be non-empty", cards.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> cards.add("base.SyntheticCard"));
    }

    @Test
    public void protobufBinaryAndJsonFormatAndGsonRoundTripCleanly() throws Exception {
        Types.CardP card = Types.CardP.newBuilder()
                .setId("card-infra-test-1")
                .setName("Bloodrunner")
                .setSet("base")
                .setDepleted(false)
                .setPlayable(Types.PlayableP.newBuilder().setCost("2").build())
                .setDamagable(Types.DamagableP.newBuilder()
                        .setCombat(Types.Combat.newBuilder().setAttack(3).setHealth(2).build())
                        .build())
                .build();

        byte[] wire = card.toByteArray();
        Types.CardP decoded = Types.CardP.parseFrom(wire);
        assertEquals(card, decoded);

        String protoJson = JsonFormat.printer().omittingInsignificantWhitespace().print(card);
        Types.CardP.Builder rebuilt = Types.CardP.newBuilder();
        JsonFormat.parser().merge(protoJson, rebuilt);
        assertEquals(card, rebuilt.build());

        JsonObject parsed = new Gson().fromJson(protoJson, JsonObject.class);
        assertEquals("Bloodrunner", parsed.get("name").getAsString());
        assertEquals("2", parsed.getAsJsonObject("playable").get("cost").getAsString());
        assertEquals(3, parsed.getAsJsonObject("damagable").getAsJsonObject("combat").get("attack").getAsInt());
    }

    @Test
    public void commonsLang3RuntimeUtilitiesAndServletWebsocketAnnotationsLoadCleanly() {
        String trace = ExceptionUtils.getStackTrace(new IllegalStateException("toolchain-probe"));
        assertTrue(trace.contains("toolchain-probe"));

        AtomicReference<String> captured = new AtomicReference<>();
        TriConsumer<String, String, Integer> consumer = (a, b, c) -> captured.set(a + ":" + b + ":" + c);
        consumer.accept("java", "release", 11);
        assertEquals("java:release:11", captured.get());

        Class<?>[] endpoints = {
                GeneralEndpoint.class,
                GameEndpoint.class,
                AiEndpoint.class,
                AiVsAiEndpoint.class,
                DraftEndpoint.class,
                SpectatorEndpoint.class,
                TutorialEndpoint.class
        };
        for (Class<?> endpoint : endpoints) {
            ServerEndpoint annotation = endpoint.getAnnotation(ServerEndpoint.class);
            assertNotNull("Missing @ServerEndpoint on " + endpoint.getSimpleName(), annotation);
            assertTrue("Endpoint path must start with '/'", annotation.value().startsWith("/"));
        }

        assertNotNull("HealthServlet must declare @WebServlet", HealthServlet.class.getAnnotation(WebServlet.class));
        assertNotNull("ServerLifecycleListener must declare @WebListener",
                ServerLifecycleListener.class.getAnnotation(WebListener.class));
    }

    @Test
    public void pomXmlExistsWithUtf8AndRelease11Configuration() throws Exception {
        Path pom = Paths.get("pom.xml");
        assertTrue("Expected Server/pom.xml in working directory", Files.isRegularFile(pom));
        String content = Files.readString(pom);
        assertTrue(content.contains("<project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>"));
        assertTrue(content.contains("<project.reporting.outputEncoding>UTF-8</project.reporting.outputEncoding>"));
        assertTrue(content.contains("<java.release>11</java.release>"));
        assertFalse(content.contains("javaee-endorsed-api"));
    }
}
