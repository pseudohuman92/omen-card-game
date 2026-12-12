#
# BSD 3-Clause License
#
# Copyright (c) 2018 - 2023, Oleg Malyavkin
# All rights reserved.
#
# Redistribution and use in source and binary forms, with or without
# modification, are permitted provided that the following conditions are met:
#
# * Redistributions of source code must retain the above copyright notice, this
#   list of conditions and the following disclaimer.
#
# * Redistributions in binary form must reproduce the above copyright notice,
#   this list of conditions and the following disclaimer in the documentation
#   and/or other materials provided with the distribution.
#
# * Neither the name of the copyright holder nor the names of its
#   contributors may be used to endorse or promote products derived from
#   this software without specific prior written permission.
#
# THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
# AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
# IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
# DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
# FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
# DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
# SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
# CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
# OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
# OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

# DEBUG_TAB redefine this "  " if you need, example: const DEBUG_TAB = "\t"

const PROTO_VERSION = 3

const DEBUG_TAB : String = "  "

enum PB_ERR {
	NO_ERRORS = 0,
	VARINT_NOT_FOUND = -1,
	REPEATED_COUNT_NOT_FOUND = -2,
	REPEATED_COUNT_MISMATCH = -3,
	LENGTHDEL_SIZE_NOT_FOUND = -4,
	LENGTHDEL_SIZE_MISMATCH = -5,
	PACKAGE_SIZE_MISMATCH = -6,
	UNDEFINED_STATE = -7,
	PARSE_INCOMPLETE = -8,
	REQUIRED_FIELDS = -9
}

enum PB_DATA_TYPE {
	INT32 = 0,
	SINT32 = 1,
	UINT32 = 2,
	INT64 = 3,
	SINT64 = 4,
	UINT64 = 5,
	BOOL = 6,
	ENUM = 7,
	FIXED32 = 8,
	SFIXED32 = 9,
	FLOAT = 10,
	FIXED64 = 11,
	SFIXED64 = 12,
	DOUBLE = 13,
	STRING = 14,
	BYTES = 15,
	MESSAGE = 16,
	MAP = 17
}

const DEFAULT_VALUES_2 = {
	PB_DATA_TYPE.INT32: null,
	PB_DATA_TYPE.SINT32: null,
	PB_DATA_TYPE.UINT32: null,
	PB_DATA_TYPE.INT64: null,
	PB_DATA_TYPE.SINT64: null,
	PB_DATA_TYPE.UINT64: null,
	PB_DATA_TYPE.BOOL: null,
	PB_DATA_TYPE.ENUM: null,
	PB_DATA_TYPE.FIXED32: null,
	PB_DATA_TYPE.SFIXED32: null,
	PB_DATA_TYPE.FLOAT: null,
	PB_DATA_TYPE.FIXED64: null,
	PB_DATA_TYPE.SFIXED64: null,
	PB_DATA_TYPE.DOUBLE: null,
	PB_DATA_TYPE.STRING: null,
	PB_DATA_TYPE.BYTES: null,
	PB_DATA_TYPE.MESSAGE: null,
	PB_DATA_TYPE.MAP: null
}

const DEFAULT_VALUES_3 = {
	PB_DATA_TYPE.INT32: 0,
	PB_DATA_TYPE.SINT32: 0,
	PB_DATA_TYPE.UINT32: 0,
	PB_DATA_TYPE.INT64: 0,
	PB_DATA_TYPE.SINT64: 0,
	PB_DATA_TYPE.UINT64: 0,
	PB_DATA_TYPE.BOOL: false,
	PB_DATA_TYPE.ENUM: 0,
	PB_DATA_TYPE.FIXED32: 0,
	PB_DATA_TYPE.SFIXED32: 0,
	PB_DATA_TYPE.FLOAT: 0.0,
	PB_DATA_TYPE.FIXED64: 0,
	PB_DATA_TYPE.SFIXED64: 0,
	PB_DATA_TYPE.DOUBLE: 0.0,
	PB_DATA_TYPE.STRING: "",
	PB_DATA_TYPE.BYTES: [],
	PB_DATA_TYPE.MESSAGE: null,
	PB_DATA_TYPE.MAP: []
}

enum PB_TYPE {
	VARINT = 0,
	FIX64 = 1,
	LENGTHDEL = 2,
	STARTGROUP = 3,
	ENDGROUP = 4,
	FIX32 = 5,
	UNDEFINED = 8
}

enum PB_RULE {
	OPTIONAL = 0,
	REQUIRED = 1,
	REPEATED = 2,
	RESERVED = 3
}

enum PB_SERVICE_STATE {
	FILLED = 0,
	UNFILLED = 1
}

class PBField:
	func _init(a_name : String, a_type : int, a_rule : int, a_tag : int, packed : bool, a_value = null):
		name = a_name
		type = a_type
		rule = a_rule
		tag = a_tag
		option_packed = packed
		value = a_value

	var name : String
	var type : int
	var rule : int
	var tag : int
	var option_packed : bool
	var value
	var is_map_field : bool = false
	var option_default : bool = false

class PBTypeTag:
	var ok : bool = false
	var type : int
	var tag : int
	var offset : int

class PBServiceField:
	var field : PBField
	var func_ref = null
	var state : int = PB_SERVICE_STATE.UNFILLED

class PBPacker:
	static func convert_signed(n : int) -> int:
		if n < -2147483648:
			return (n << 1) ^ (n >> 63)
		else:
			return (n << 1) ^ (n >> 31)

	static func deconvert_signed(n : int) -> int:
		if n & 0x01:
			return ~(n >> 1)
		else:
			return (n >> 1)

	static func pack_varint(value) -> PackedByteArray:
		var varint : PackedByteArray = PackedByteArray()
		if typeof(value) == TYPE_BOOL:
			if value:
				value = 1
			else:
				value = 0
		for _i in range(9):
			var b = value & 0x7F
			value >>= 7
			if value:
				varint.append(b | 0x80)
			else:
				varint.append(b)
				break
		if varint.size() == 9 && varint[8] == 0xFF:
			varint.append(0x01)
		return varint

	static func pack_bytes(value, count : int, data_type : int) -> PackedByteArray:
		var bytes : PackedByteArray = PackedByteArray()
		if data_type == PB_DATA_TYPE.FLOAT:
			var spb : StreamPeerBuffer = StreamPeerBuffer.new()
			spb.put_float(value)
			bytes = spb.get_data_array()
		elif data_type == PB_DATA_TYPE.DOUBLE:
			var spb : StreamPeerBuffer = StreamPeerBuffer.new()
			spb.put_double(value)
			bytes = spb.get_data_array()
		else:
			for _i in range(count):
				bytes.append(value & 0xFF)
				value >>= 8
		return bytes

	static func unpack_bytes(bytes : PackedByteArray, index : int, count : int, data_type : int):
		var value = 0
		if data_type == PB_DATA_TYPE.FLOAT:
			var spb : StreamPeerBuffer = StreamPeerBuffer.new()
			for i in range(index, count + index):
				spb.put_u8(bytes[i])
			spb.seek(0)
			value = spb.get_float()
		elif data_type == PB_DATA_TYPE.DOUBLE:
			var spb : StreamPeerBuffer = StreamPeerBuffer.new()
			for i in range(index, count + index):
				spb.put_u8(bytes[i])
			spb.seek(0)
			value = spb.get_double()
		else:
			for i in range(index + count - 1, index - 1, -1):
				value |= (bytes[i] & 0xFF)
				if i != index:
					value <<= 8
		return value

	static func unpack_varint(varint_bytes) -> int:
		var value : int = 0
		for i in range(varint_bytes.size() - 1, -1, -1):
			value |= varint_bytes[i] & 0x7F
			if i != 0:
				value <<= 7
		return value

	static func pack_type_tag(type : int, tag : int) -> PackedByteArray:
		return pack_varint((tag << 3) | type)

	static func isolate_varint(bytes : PackedByteArray, index : int) -> PackedByteArray:
		var result : PackedByteArray = PackedByteArray()
		for i in range(index, bytes.size()):
			result.append(bytes[i])
			if !(bytes[i] & 0x80):
				break
		return result

	static func unpack_type_tag(bytes : PackedByteArray, index : int) -> PBTypeTag:
		var varint_bytes : PackedByteArray = isolate_varint(bytes, index)
		var result : PBTypeTag = PBTypeTag.new()
		if varint_bytes.size() != 0:
			result.ok = true
			result.offset = varint_bytes.size()
			var unpacked : int = unpack_varint(varint_bytes)
			result.type = unpacked & 0x07
			result.tag = unpacked >> 3
		return result

	static func pack_length_delimeted(type : int, tag : int, bytes : PackedByteArray) -> PackedByteArray:
		var result : PackedByteArray = pack_type_tag(type, tag)
		result.append_array(pack_varint(bytes.size()))
		result.append_array(bytes)
		return result

	static func pb_type_from_data_type(data_type : int) -> int:
		if data_type == PB_DATA_TYPE.INT32 || data_type == PB_DATA_TYPE.SINT32 || data_type == PB_DATA_TYPE.UINT32 || data_type == PB_DATA_TYPE.INT64 || data_type == PB_DATA_TYPE.SINT64 || data_type == PB_DATA_TYPE.UINT64 || data_type == PB_DATA_TYPE.BOOL || data_type == PB_DATA_TYPE.ENUM:
			return PB_TYPE.VARINT
		elif data_type == PB_DATA_TYPE.FIXED32 || data_type == PB_DATA_TYPE.SFIXED32 || data_type == PB_DATA_TYPE.FLOAT:
			return PB_TYPE.FIX32
		elif data_type == PB_DATA_TYPE.FIXED64 || data_type == PB_DATA_TYPE.SFIXED64 || data_type == PB_DATA_TYPE.DOUBLE:
			return PB_TYPE.FIX64
		elif data_type == PB_DATA_TYPE.STRING || data_type == PB_DATA_TYPE.BYTES || data_type == PB_DATA_TYPE.MESSAGE || data_type == PB_DATA_TYPE.MAP:
			return PB_TYPE.LENGTHDEL
		else:
			return PB_TYPE.UNDEFINED

	static func pack_field(field : PBField) -> PackedByteArray:
		var type : int = pb_type_from_data_type(field.type)
		var type_copy : int = type
		if field.rule == PB_RULE.REPEATED && field.option_packed:
			type = PB_TYPE.LENGTHDEL
		var head : PackedByteArray = pack_type_tag(type, field.tag)
		var data : PackedByteArray = PackedByteArray()
		if type == PB_TYPE.VARINT:
			var value
			if field.rule == PB_RULE.REPEATED:
				for v in field.value:
					data.append_array(head)
					if field.type == PB_DATA_TYPE.SINT32 || field.type == PB_DATA_TYPE.SINT64:
						value = convert_signed(v)
					else:
						value = v
					data.append_array(pack_varint(value))
				return data
			else:
				if field.type == PB_DATA_TYPE.SINT32 || field.type == PB_DATA_TYPE.SINT64:
					value = convert_signed(field.value)
				else:
					value = field.value
				data = pack_varint(value)
		elif type == PB_TYPE.FIX32:
			if field.rule == PB_RULE.REPEATED:
				for v in field.value:
					data.append_array(head)
					data.append_array(pack_bytes(v, 4, field.type))
				return data
			else:
				data.append_array(pack_bytes(field.value, 4, field.type))
		elif type == PB_TYPE.FIX64:
			if field.rule == PB_RULE.REPEATED:
				for v in field.value:
					data.append_array(head)
					data.append_array(pack_bytes(v, 8, field.type))
				return data
			else:
				data.append_array(pack_bytes(field.value, 8, field.type))
		elif type == PB_TYPE.LENGTHDEL:
			if field.rule == PB_RULE.REPEATED:
				if type_copy == PB_TYPE.VARINT:
					if field.type == PB_DATA_TYPE.SINT32 || field.type == PB_DATA_TYPE.SINT64:
						var signed_value : int
						for v in field.value:
							signed_value = convert_signed(v)
							data.append_array(pack_varint(signed_value))
					else:
						for v in field.value:
							data.append_array(pack_varint(v))
					return pack_length_delimeted(type, field.tag, data)
				elif type_copy == PB_TYPE.FIX32:
					for v in field.value:
						data.append_array(pack_bytes(v, 4, field.type))
					return pack_length_delimeted(type, field.tag, data)
				elif type_copy == PB_TYPE.FIX64:
					for v in field.value:
						data.append_array(pack_bytes(v, 8, field.type))
					return pack_length_delimeted(type, field.tag, data)
				elif field.type == PB_DATA_TYPE.STRING:
					for v in field.value:
						var obj = v.to_utf8_buffer()
						data.append_array(pack_length_delimeted(type, field.tag, obj))
					return data
				elif field.type == PB_DATA_TYPE.BYTES:
					for v in field.value:
						data.append_array(pack_length_delimeted(type, field.tag, v))
					return data
				elif typeof(field.value[0]) == TYPE_OBJECT:
					for v in field.value:
						var obj : PackedByteArray = v.to_bytes()
						data.append_array(pack_length_delimeted(type, field.tag, obj))
					return data
			else:
				if field.type == PB_DATA_TYPE.STRING:
					var str_bytes : PackedByteArray = field.value.to_utf8_buffer()
					if PROTO_VERSION == 2 || (PROTO_VERSION == 3 && str_bytes.size() > 0):
						data.append_array(str_bytes)
						return pack_length_delimeted(type, field.tag, data)
				if field.type == PB_DATA_TYPE.BYTES:
					if PROTO_VERSION == 2 || (PROTO_VERSION == 3 && field.value.size() > 0):
						data.append_array(field.value)
						return pack_length_delimeted(type, field.tag, data)
				elif typeof(field.value) == TYPE_OBJECT:
					var obj : PackedByteArray = field.value.to_bytes()
					if obj.size() > 0:
						data.append_array(obj)
					return pack_length_delimeted(type, field.tag, data)
				else:
					pass
		if data.size() > 0:
			head.append_array(data)
			return head
		else:
			return data

	static func unpack_field(bytes : PackedByteArray, offset : int, field : PBField, type : int, message_func_ref) -> int:
		if field.rule == PB_RULE.REPEATED && type != PB_TYPE.LENGTHDEL && field.option_packed:
			var count = isolate_varint(bytes, offset)
			if count.size() > 0:
				offset += count.size()
				count = unpack_varint(count)
				if type == PB_TYPE.VARINT:
					var val
					var counter = offset + count
					while offset < counter:
						val = isolate_varint(bytes, offset)
						if val.size() > 0:
							offset += val.size()
							val = unpack_varint(val)
							if field.type == PB_DATA_TYPE.SINT32 || field.type == PB_DATA_TYPE.SINT64:
								val = deconvert_signed(val)
							elif field.type == PB_DATA_TYPE.BOOL:
								if val:
									val = true
								else:
									val = false
							field.value.append(val)
						else:
							return PB_ERR.REPEATED_COUNT_MISMATCH
					return offset
				elif type == PB_TYPE.FIX32 || type == PB_TYPE.FIX64:
					var type_size
					if type == PB_TYPE.FIX32:
						type_size = 4
					else:
						type_size = 8
					var val
					var counter = offset + count
					while offset < counter:
						if (offset + type_size) > bytes.size():
							return PB_ERR.REPEATED_COUNT_MISMATCH
						val = unpack_bytes(bytes, offset, type_size, field.type)
						offset += type_size
						field.value.append(val)
					return offset
			else:
				return PB_ERR.REPEATED_COUNT_NOT_FOUND
		else:
			if type == PB_TYPE.VARINT:
				var val = isolate_varint(bytes, offset)
				if val.size() > 0:
					offset += val.size()
					val = unpack_varint(val)
					if field.type == PB_DATA_TYPE.SINT32 || field.type == PB_DATA_TYPE.SINT64:
						val = deconvert_signed(val)
					elif field.type == PB_DATA_TYPE.BOOL:
						if val:
							val = true
						else:
							val = false
					if field.rule == PB_RULE.REPEATED:
						field.value.append(val)
					else:
						field.value = val
				else:
					return PB_ERR.VARINT_NOT_FOUND
				return offset
			elif type == PB_TYPE.FIX32 || type == PB_TYPE.FIX64:
				var type_size
				if type == PB_TYPE.FIX32:
					type_size = 4
				else:
					type_size = 8
				var val
				if (offset + type_size) > bytes.size():
					return PB_ERR.REPEATED_COUNT_MISMATCH
				val = unpack_bytes(bytes, offset, type_size, field.type)
				offset += type_size
				if field.rule == PB_RULE.REPEATED:
					field.value.append(val)
				else:
					field.value = val
				return offset
			elif type == PB_TYPE.LENGTHDEL:
				var inner_size = isolate_varint(bytes, offset)
				if inner_size.size() > 0:
					offset += inner_size.size()
					inner_size = unpack_varint(inner_size)
					if inner_size >= 0:
						if inner_size + offset > bytes.size():
							return PB_ERR.LENGTHDEL_SIZE_MISMATCH
						if message_func_ref != null:
							var message = message_func_ref.call()
							if inner_size > 0:
								var sub_offset = message.from_bytes(bytes, offset, inner_size + offset)
								if sub_offset > 0:
									if sub_offset - offset >= inner_size:
										offset = sub_offset
										return offset
									else:
										return PB_ERR.LENGTHDEL_SIZE_MISMATCH
								return sub_offset
							else:
								return offset
						elif field.type == PB_DATA_TYPE.STRING:
							var str_bytes : PackedByteArray = PackedByteArray()
							for i in range(offset, inner_size + offset):
								str_bytes.append(bytes[i])
							if field.rule == PB_RULE.REPEATED:
								field.value.append(str_bytes.get_string_from_utf8())
							else:
								field.value = str_bytes.get_string_from_utf8()
							return offset + inner_size
						elif field.type == PB_DATA_TYPE.BYTES:
							var val_bytes : PackedByteArray = PackedByteArray()
							for i in range(offset, inner_size + offset):
								val_bytes.append(bytes[i])
							if field.rule == PB_RULE.REPEATED:
								field.value.append(val_bytes)
							else:
								field.value = val_bytes
							return offset + inner_size
					else:
						return PB_ERR.LENGTHDEL_SIZE_NOT_FOUND
				else:
					return PB_ERR.LENGTHDEL_SIZE_NOT_FOUND
		return PB_ERR.UNDEFINED_STATE

	static func skip_unknown_field(bytes : PackedByteArray, offset : int, limit : int, wire_type : int) -> int:
		# Proto3 receivers must skip unrecognized tags without interpreting their payload as tags.
		if wire_type == PB_TYPE.VARINT:
			var value = isolate_varint(bytes, offset)
			if value.is_empty() or offset + value.size() > limit:
				return PB_ERR.PACKAGE_SIZE_MISMATCH
			return offset + value.size()
		if wire_type == PB_TYPE.FIX64:
			return offset + 8 if offset + 8 <= limit else PB_ERR.PACKAGE_SIZE_MISMATCH
		if wire_type == PB_TYPE.FIX32:
			return offset + 4 if offset + 4 <= limit else PB_ERR.PACKAGE_SIZE_MISMATCH
		if wire_type == PB_TYPE.LENGTHDEL:
			var length_bytes = isolate_varint(bytes, offset)
			if length_bytes.is_empty() or offset + length_bytes.size() > limit:
				return PB_ERR.PACKAGE_SIZE_MISMATCH
			var size = unpack_varint(length_bytes)
			var next = offset + length_bytes.size() + size
			return next if size >= 0 and next <= limit else PB_ERR.PACKAGE_SIZE_MISMATCH
		return PB_ERR.UNDEFINED_STATE

	static func unpack_message(data, bytes : PackedByteArray, offset : int, limit : int) -> int:
		while offset < limit:
			var tt : PBTypeTag = unpack_type_tag(bytes, offset)
			if not tt.ok or offset + tt.offset > limit:
				return PB_ERR.PACKAGE_SIZE_MISMATCH
			offset += tt.offset
			var res : int
			if data.has(tt.tag):
				var service : PBServiceField = data[tt.tag]
				var type : int = pb_type_from_data_type(service.field.type)
				if type == tt.type || (tt.type == PB_TYPE.LENGTHDEL && service.field.rule == PB_RULE.REPEATED && service.field.option_packed):
					res = unpack_field(bytes, offset, service.field, type, service.func_ref)
					if res > 0 and res <= limit:
						service.state = PB_SERVICE_STATE.FILLED
					elif res > limit:
						return PB_ERR.PACKAGE_SIZE_MISMATCH
					else:
						return res
				else:
					res = skip_unknown_field(bytes, offset, limit, tt.type)
			else:
				res = skip_unknown_field(bytes, offset, limit, tt.type)
			if res <= offset or res > limit:
				return PB_ERR.PACKAGE_SIZE_MISMATCH if res >= 0 else res
			offset = res
		return offset

	static func pack_message(data) -> PackedByteArray:
		var DEFAULT_VALUES
		if PROTO_VERSION == 2:
			DEFAULT_VALUES = DEFAULT_VALUES_2
		elif PROTO_VERSION == 3:
			DEFAULT_VALUES = DEFAULT_VALUES_3
		var result : PackedByteArray = PackedByteArray()
		var keys : Array = data.keys()
		keys.sort()
		for i in keys:
			if data[i].field.value != null:
				if data[i].state == PB_SERVICE_STATE.UNFILLED \
				&& !data[i].field.is_map_field \
				&& typeof(data[i].field.value) == typeof(DEFAULT_VALUES[data[i].field.type]) \
				&& data[i].field.value == DEFAULT_VALUES[data[i].field.type]:
					continue
				elif data[i].field.rule == PB_RULE.REPEATED && data[i].field.value.size() == 0:
					continue
				result.append_array(pack_field(data[i].field))
			elif data[i].field.rule == PB_RULE.REQUIRED:
				print("Error: required field is not filled: Tag:", data[i].field.tag)
				return PackedByteArray()
		return result

	static func check_required(data) -> bool:
		var keys : Array = data.keys()
		for i in keys:
			if data[i].field.rule == PB_RULE.REQUIRED && data[i].state == PB_SERVICE_STATE.UNFILLED:
				return false
		return true

	static func construct_map(key_values):
		var result = {}
		for kv in key_values:
			result[kv.get_key()] = kv.get_value()
		return result

	static func tabulate(text : String, nesting : int) -> String:
		var tab : String = ""
		for _i in range(nesting):
			tab += DEBUG_TAB
		return tab + text

	static func value_to_string(value, field : PBField, nesting : int) -> String:
		var result : String = ""
		var text : String
		if field.type == PB_DATA_TYPE.MESSAGE:
			result += "{"
			nesting += 1
			text = message_to_string(value.data, nesting)
			if text != "":
				result += "\n" + text
				nesting -= 1
				result += tabulate("}", nesting)
			else:
				nesting -= 1
				result += "}"
		elif field.type == PB_DATA_TYPE.BYTES:
			result += "<"
			for i in range(value.size()):
				result += str(value[i])
				if i != (value.size() - 1):
					result += ", "
			result += ">"
		elif field.type == PB_DATA_TYPE.STRING:
			result += "\"" + value + "\""
		elif field.type == PB_DATA_TYPE.ENUM:
			result += "ENUM::" + str(value)
		else:
			result += str(value)
		return result

	static func field_to_string(field : PBField, nesting : int) -> String:
		var result : String = tabulate(field.name + ": ", nesting)
		if field.type == PB_DATA_TYPE.MAP:
			if field.value.size() > 0:
				result += "(\n"
				nesting += 1
				for i in range(field.value.size()):
					var local_key_value = field.value[i].data[1].field
					result += tabulate(value_to_string(local_key_value.value, local_key_value, nesting), nesting) + ": "
					local_key_value = field.value[i].data[2].field
					result += value_to_string(local_key_value.value, local_key_value, nesting)
					if i != (field.value.size() - 1):
						result += ","
					result += "\n"
				nesting -= 1
				result += tabulate(")", nesting)
			else:
				result += "()"
		elif field.rule == PB_RULE.REPEATED:
			if field.value.size() > 0:
				result += "[\n"
				nesting += 1
				for i in range(field.value.size()):
					result += tabulate(str(i) + ": ", nesting)
					result += value_to_string(field.value[i], field, nesting)
					if i != (field.value.size() - 1):
						result += ","
					result += "\n"
				nesting -= 1
				result += tabulate("]", nesting)
			else:
				result += "[]"
		else:
			result += value_to_string(field.value, field, nesting)
		result += ";\n"
		return result

	static func message_to_string(data, nesting : int = 0) -> String:
		var DEFAULT_VALUES
		if PROTO_VERSION == 2:
			DEFAULT_VALUES = DEFAULT_VALUES_2
		elif PROTO_VERSION == 3:
			DEFAULT_VALUES = DEFAULT_VALUES_3
		var result : String = ""
		var keys : Array = data.keys()
		keys.sort()
		for i in keys:
			if data[i].field.value != null:
				if data[i].state == PB_SERVICE_STATE.UNFILLED \
				&& !data[i].field.is_map_field \
				&& typeof(data[i].field.value) == typeof(DEFAULT_VALUES[data[i].field.type]) \
				&& data[i].field.value == DEFAULT_VALUES[data[i].field.type]:
					continue
				elif data[i].field.rule == PB_RULE.REPEATED && data[i].field.value.size() == 0:
					continue
				result += field_to_string(data[i].field, nesting)
			elif data[i].field.rule == PB_RULE.REQUIRED:
				result += data[i].field.name + ": " + "error"
		return result



############### USER DATA BEGIN ################


class LoginResponse:
	func _init():
		var service

		__gameId = PBField.new("gameId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __gameId
		data[__gameId.tag] = service

		__playerId = PBField.new("playerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __playerId
		data[__playerId.tag] = service

		__sessionToken = PBField.new("sessionToken", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __sessionToken
		data[__sessionToken.tag] = service

		__sessionId = PBField.new("sessionId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __sessionId
		data[__sessionId.tag] = service

		__displayName = PBField.new("displayName", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __displayName
		data[__displayName.tag] = service

		__constructedRank = PBField.new("constructedRank", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __constructedRank
		service.func_ref = Callable(self, "new_constructedRank")
		data[__constructedRank.tag] = service

		__draftRank = PBField.new("draftRank", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __draftRank
		service.func_ref = Callable(self, "new_draftRank")
		data[__draftRank.tag] = service

		var __activeRuns_default: Array[RunStateP] = []
		__activeRuns = PBField.new("activeRuns", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 8, true, __activeRuns_default)
		service = PBServiceField.new()
		service.field = __activeRuns
		service.func_ref = Callable(self, "add_activeRuns")
		data[__activeRuns.tag] = service

		var __selectedCardVariants_default: Array[CardVariantPreferenceP] = []
		__selectedCardVariants = PBField.new("selectedCardVariants", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 9, true, __selectedCardVariants_default)
		service = PBServiceField.new()
		service.field = __selectedCardVariants
		service.func_ref = Callable(self, "add_selectedCardVariants")
		data[__selectedCardVariants.tag] = service

		var __ownedCardVariants_default: Array[String] = []
		__ownedCardVariants = PBField.new("ownedCardVariants", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 10, true, __ownedCardVariants_default)
		service = PBServiceField.new()
		service.field = __ownedCardVariants
		data[__ownedCardVariants.tag] = service

		__cosmeticCurrencyBalance = PBField.new("cosmeticCurrencyBalance", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __cosmeticCurrencyBalance
		data[__cosmeticCurrencyBalance.tag] = service

		var __ownedCosmetics_default: Array[String] = []
		__ownedCosmetics = PBField.new("ownedCosmetics", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 12, true, __ownedCosmetics_default)
		service = PBServiceField.new()
		service.field = __ownedCosmetics
		data[__ownedCosmetics.tag] = service

		__equippedThemeId = PBField.new("equippedThemeId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __equippedThemeId
		data[__equippedThemeId.tag] = service

		__equippedCardBackId = PBField.new("equippedCardBackId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 14, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __equippedCardBackId
		data[__equippedCardBackId.tag] = service

		__game_type = PBField.new("game_type", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 15, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __game_type
		data[__game_type.tag] = service

		__ai_id = PBField.new("ai_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 16, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __ai_id
		data[__ai_id.tag] = service

		__series_id = PBField.new("series_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 17, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __series_id
		data[__series_id.tag] = service

		__is_registered = PBField.new("is_registered", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 18, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __is_registered
		data[__is_registered.tag] = service

		__account_email = PBField.new("account_email", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 19, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __account_email
		data[__account_email.tag] = service

		var __linked_providers_default: Array[String] = []
		__linked_providers = PBField.new("linked_providers", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 20, true, __linked_providers_default)
		service = PBServiceField.new()
		service.field = __linked_providers
		data[__linked_providers.tag] = service

	var data = {}

	var __gameId: PBField
	func get_gameId() -> String:
		return __gameId.value
	func clear_gameId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__gameId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_gameId(value : String) -> void:
		__gameId.value = value

	var __playerId: PBField
	func get_playerId() -> String:
		return __playerId.value
	func clear_playerId() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__playerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_playerId(value : String) -> void:
		__playerId.value = value

	var __sessionToken: PBField
	func get_sessionToken() -> String:
		return __sessionToken.value
	func clear_sessionToken() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__sessionToken.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_sessionToken(value : String) -> void:
		__sessionToken.value = value

	var __sessionId: PBField
	func get_sessionId() -> String:
		return __sessionId.value
	func clear_sessionId() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__sessionId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_sessionId(value : String) -> void:
		__sessionId.value = value

	var __displayName: PBField
	func get_displayName() -> String:
		return __displayName.value
	func clear_displayName() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__displayName.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_displayName(value : String) -> void:
		__displayName.value = value

	var __constructedRank: PBField
	func get_constructedRank() -> RankInfoP:
		return __constructedRank.value
	func clear_constructedRank() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__constructedRank.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_constructedRank() -> RankInfoP:
		__constructedRank.value = RankInfoP.new()
		return __constructedRank.value

	var __draftRank: PBField
	func get_draftRank() -> RankInfoP:
		return __draftRank.value
	func clear_draftRank() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__draftRank.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_draftRank() -> RankInfoP:
		__draftRank.value = RankInfoP.new()
		return __draftRank.value

	var __activeRuns: PBField
	func get_activeRuns() -> Array[RunStateP]:
		return __activeRuns.value
	func clear_activeRuns() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__activeRuns.value = []
	func add_activeRuns() -> RunStateP:
		var element = RunStateP.new()
		__activeRuns.value.append(element)
		return element

	var __selectedCardVariants: PBField
	func get_selectedCardVariants() -> Array[CardVariantPreferenceP]:
		return __selectedCardVariants.value
	func clear_selectedCardVariants() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__selectedCardVariants.value = []
	func add_selectedCardVariants() -> CardVariantPreferenceP:
		var element = CardVariantPreferenceP.new()
		__selectedCardVariants.value.append(element)
		return element

	var __ownedCardVariants: PBField
	func get_ownedCardVariants() -> Array[String]:
		return __ownedCardVariants.value
	func clear_ownedCardVariants() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__ownedCardVariants.value = []
	func add_ownedCardVariants(value : String) -> void:
		__ownedCardVariants.value.append(value)

	var __cosmeticCurrencyBalance: PBField
	func get_cosmeticCurrencyBalance() -> int:
		return __cosmeticCurrencyBalance.value
	func clear_cosmeticCurrencyBalance() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__cosmeticCurrencyBalance.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_cosmeticCurrencyBalance(value : int) -> void:
		__cosmeticCurrencyBalance.value = value

	var __ownedCosmetics: PBField
	func get_ownedCosmetics() -> Array[String]:
		return __ownedCosmetics.value
	func clear_ownedCosmetics() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__ownedCosmetics.value = []
	func add_ownedCosmetics(value : String) -> void:
		__ownedCosmetics.value.append(value)

	var __equippedThemeId: PBField
	func get_equippedThemeId() -> String:
		return __equippedThemeId.value
	func clear_equippedThemeId() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__equippedThemeId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_equippedThemeId(value : String) -> void:
		__equippedThemeId.value = value

	var __equippedCardBackId: PBField
	func get_equippedCardBackId() -> String:
		return __equippedCardBackId.value
	func clear_equippedCardBackId() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__equippedCardBackId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_equippedCardBackId(value : String) -> void:
		__equippedCardBackId.value = value

	var __game_type: PBField
	func get_game_type():
		return __game_type.value
	func clear_game_type() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__game_type.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_game_type(value) -> void:
		__game_type.value = value

	var __ai_id: PBField
	func get_ai_id() -> String:
		return __ai_id.value
	func clear_ai_id() -> void:
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__ai_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_ai_id(value : String) -> void:
		__ai_id.value = value

	var __series_id: PBField
	func get_series_id() -> String:
		return __series_id.value
	func clear_series_id() -> void:
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__series_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_series_id(value : String) -> void:
		__series_id.value = value

	var __is_registered: PBField
	func get_is_registered() -> bool:
		return __is_registered.value
	func clear_is_registered() -> void:
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__is_registered.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_is_registered(value : bool) -> void:
		__is_registered.value = value

	var __account_email: PBField
	func get_account_email() -> String:
		return __account_email.value
	func clear_account_email() -> void:
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__account_email.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_account_email(value : String) -> void:
		__account_email.value = value

	var __linked_providers: PBField
	func get_linked_providers() -> Array[String]:
		return __linked_providers.value
	func clear_linked_providers() -> void:
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__linked_providers.value = []
	func add_linked_providers(value : String) -> void:
		__linked_providers.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class NewGame:
	func _init():
		var service

		__gameType = PBField.new("gameType", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __gameType
		data[__gameType.tag] = service

		__aiId = PBField.new("aiId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __aiId
		data[__aiId.tag] = service

		__game = PBField.new("game", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __game
		service.func_ref = Callable(self, "new_game")
		data[__game.tag] = service

		__runId = PBField.new("runId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __runId
		data[__runId.tag] = service

		__runFormat = PBField.new("runFormat", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __runFormat
		data[__runFormat.tag] = service

		__series = PBField.new("series", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __series
		service.func_ref = Callable(self, "new_series")
		data[__series.tag] = service

		__is_spectator = PBField.new("is_spectator", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __is_spectator
		data[__is_spectator.tag] = service

		__room_code = PBField.new("room_code", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __room_code
		data[__room_code.tag] = service

		__spectator_count = PBField.new("spectator_count", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __spectator_count
		data[__spectator_count.tag] = service

		__allow_spectators = PBField.new("allow_spectators", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __allow_spectators
		data[__allow_spectators.tag] = service

		__is_private = PBField.new("is_private", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __is_private
		data[__is_private.tag] = service

		__card_format = PBField.new("card_format", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __card_format
		data[__card_format.tag] = service

		__ai_difficulty = PBField.new("ai_difficulty", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __ai_difficulty
		data[__ai_difficulty.tag] = service

	var data = {}

	var __gameType: PBField
	func get_gameType():
		return __gameType.value
	func clear_gameType() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__gameType.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_gameType(value) -> void:
		__gameType.value = value

	var __aiId: PBField
	func get_aiId() -> String:
		return __aiId.value
	func clear_aiId() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__aiId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_aiId(value : String) -> void:
		__aiId.value = value

	var __game: PBField
	func get_game() -> GameStateP:
		return __game.value
	func clear_game() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__game.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_game() -> GameStateP:
		__game.value = GameStateP.new()
		return __game.value

	var __runId: PBField
	func get_runId() -> String:
		return __runId.value
	func clear_runId() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_runId(value : String) -> void:
		__runId.value = value

	var __runFormat: PBField
	func get_runFormat():
		return __runFormat.value
	func clear_runFormat() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__runFormat.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_runFormat(value) -> void:
		__runFormat.value = value

	var __series: PBField
	func get_series() -> SeriesStateP:
		return __series.value
	func clear_series() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__series.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_series() -> SeriesStateP:
		__series.value = SeriesStateP.new()
		return __series.value

	var __is_spectator: PBField
	func get_is_spectator() -> bool:
		return __is_spectator.value
	func clear_is_spectator() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__is_spectator.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_is_spectator(value : bool) -> void:
		__is_spectator.value = value

	var __room_code: PBField
	func get_room_code() -> String:
		return __room_code.value
	func clear_room_code() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__room_code.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_room_code(value : String) -> void:
		__room_code.value = value

	var __spectator_count: PBField
	func get_spectator_count() -> int:
		return __spectator_count.value
	func clear_spectator_count() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__spectator_count.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_spectator_count(value : int) -> void:
		__spectator_count.value = value

	var __allow_spectators: PBField
	func get_allow_spectators() -> bool:
		return __allow_spectators.value
	func clear_allow_spectators() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__allow_spectators.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_allow_spectators(value : bool) -> void:
		__allow_spectators.value = value

	var __is_private: PBField
	func get_is_private() -> bool:
		return __is_private.value
	func clear_is_private() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__is_private.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_is_private(value : bool) -> void:
		__is_private.value = value

	var __card_format: PBField
	func get_card_format():
		return __card_format.value
	func clear_card_format() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__card_format.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_card_format(value) -> void:
		__card_format.value = value

	var __ai_difficulty: PBField
	func get_ai_difficulty():
		return __ai_difficulty.value
	func clear_ai_difficulty() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__ai_difficulty.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_ai_difficulty(value) -> void:
		__ai_difficulty.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class NewDraft:
	func _init():
		var service

		__draft = PBField.new("draft", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __draft
		service.func_ref = Callable(self, "new_draft")
		data[__draft.tag] = service

		__room_code = PBField.new("room_code", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __room_code
		data[__room_code.tag] = service

		__is_private = PBField.new("is_private", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __is_private
		data[__is_private.tag] = service

		__best_of_three = PBField.new("best_of_three", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __best_of_three
		data[__best_of_three.tag] = service

		__allow_spectators = PBField.new("allow_spectators", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __allow_spectators
		data[__allow_spectators.tag] = service

	var data = {}

	var __draft: PBField
	func get_draft() -> DraftState:
		return __draft.value
	func clear_draft() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__draft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_draft() -> DraftState:
		__draft.value = DraftState.new()
		return __draft.value

	var __room_code: PBField
	func get_room_code() -> String:
		return __room_code.value
	func clear_room_code() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__room_code.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_room_code(value : String) -> void:
		__room_code.value = value

	var __is_private: PBField
	func get_is_private() -> bool:
		return __is_private.value
	func clear_is_private() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__is_private.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_is_private(value : bool) -> void:
		__is_private.value = value

	var __best_of_three: PBField
	func get_best_of_three() -> bool:
		return __best_of_three.value
	func clear_best_of_three() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__best_of_three.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_best_of_three(value : bool) -> void:
		__best_of_three.value = value

	var __allow_spectators: PBField
	func get_allow_spectators() -> bool:
		return __allow_spectators.value
	func clear_allow_spectators() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__allow_spectators.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_allow_spectators(value : bool) -> void:
		__allow_spectators.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class GetCollectionResponse:
	func _init():
		var service

		var __cards_default: Array[CardP] = []
		__cards = PBField.new("cards", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __cards_default)
		service = PBServiceField.new()
		service.field = __cards
		service.func_ref = Callable(self, "add_cards")
		data[__cards.tag] = service

		var __availableVariants_default: Array[CardVariantCatalogEntryP] = []
		__availableVariants = PBField.new("availableVariants", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 2, true, __availableVariants_default)
		service = PBServiceField.new()
		service.field = __availableVariants
		service.func_ref = Callable(self, "add_availableVariants")
		data[__availableVariants.tag] = service

		var __selectedVariants_default: Array[CardVariantPreferenceP] = []
		__selectedVariants = PBField.new("selectedVariants", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 3, true, __selectedVariants_default)
		service = PBServiceField.new()
		service.field = __selectedVariants
		service.func_ref = Callable(self, "add_selectedVariants")
		data[__selectedVariants.tag] = service

	var data = {}

	var __cards: PBField
	func get_cards() -> Array[CardP]:
		return __cards.value
	func clear_cards() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__cards.value = []
	func add_cards() -> CardP:
		var element = CardP.new()
		__cards.value.append(element)
		return element

	var __availableVariants: PBField
	func get_availableVariants() -> Array[CardVariantCatalogEntryP]:
		return __availableVariants.value
	func clear_availableVariants() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__availableVariants.value = []
	func add_availableVariants() -> CardVariantCatalogEntryP:
		var element = CardVariantCatalogEntryP.new()
		__availableVariants.value.append(element)
		return element

	var __selectedVariants: PBField
	func get_selectedVariants() -> Array[CardVariantPreferenceP]:
		return __selectedVariants.value
	func clear_selectedVariants() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__selectedVariants.value = []
	func add_selectedVariants() -> CardVariantPreferenceP:
		var element = CardVariantPreferenceP.new()
		__selectedVariants.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class RunStateUpdate:
	func _init():
		var service

		__run = PBField.new("run", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __run
		service.func_ref = Callable(self, "new_run")
		data[__run.tag] = service

		__errorMessage = PBField.new("errorMessage", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __errorMessage
		data[__errorMessage.tag] = service

		__rejected = PBField.new("rejected", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __rejected
		data[__rejected.tag] = service

	var data = {}

	var __run: PBField
	func get_run() -> RunStateP:
		return __run.value
	func clear_run() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__run.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_run() -> RunStateP:
		__run.value = RunStateP.new()
		return __run.value

	var __errorMessage: PBField
	func get_errorMessage() -> String:
		return __errorMessage.value
	func clear_errorMessage() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__errorMessage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_errorMessage(value : String) -> void:
		__errorMessage.value = value

	var __rejected: PBField
	func get_rejected() -> bool:
		return __rejected.value
	func clear_rejected() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__rejected.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_rejected(value : bool) -> void:
		__rejected.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class ActiveRunsResponse:
	func _init():
		var service

		var __activeRuns_default: Array[RunStateP] = []
		__activeRuns = PBField.new("activeRuns", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __activeRuns_default)
		service = PBServiceField.new()
		service.field = __activeRuns
		service.func_ref = Callable(self, "add_activeRuns")
		data[__activeRuns.tag] = service

		var __recentCompletedRuns_default: Array[RunStateP] = []
		__recentCompletedRuns = PBField.new("recentCompletedRuns", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 2, true, __recentCompletedRuns_default)
		service = PBServiceField.new()
		service.field = __recentCompletedRuns
		service.func_ref = Callable(self, "add_recentCompletedRuns")
		data[__recentCompletedRuns.tag] = service

	var data = {}

	var __activeRuns: PBField
	func get_activeRuns() -> Array[RunStateP]:
		return __activeRuns.value
	func clear_activeRuns() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__activeRuns.value = []
	func add_activeRuns() -> RunStateP:
		var element = RunStateP.new()
		__activeRuns.value.append(element)
		return element

	var __recentCompletedRuns: PBField
	func get_recentCompletedRuns() -> Array[RunStateP]:
		return __recentCompletedRuns.value
	func clear_recentCompletedRuns() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__recentCompletedRuns.value = []
	func add_recentCompletedRuns() -> RunStateP:
		var element = RunStateP.new()
		__recentCompletedRuns.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CardVariantsResponse:
	func _init():
		var service

		var __selectedVariants_default: Array[CardVariantPreferenceP] = []
		__selectedVariants = PBField.new("selectedVariants", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __selectedVariants_default)
		service = PBServiceField.new()
		service.field = __selectedVariants
		service.func_ref = Callable(self, "add_selectedVariants")
		data[__selectedVariants.tag] = service

		var __ownedVariants_default: Array[String] = []
		__ownedVariants = PBField.new("ownedVariants", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 2, true, __ownedVariants_default)
		service = PBServiceField.new()
		service.field = __ownedVariants
		data[__ownedVariants.tag] = service

		var __availableVariants_default: Array[CardVariantCatalogEntryP] = []
		__availableVariants = PBField.new("availableVariants", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 3, true, __availableVariants_default)
		service = PBServiceField.new()
		service.field = __availableVariants
		service.func_ref = Callable(self, "add_availableVariants")
		data[__availableVariants.tag] = service

		__errorMessage = PBField.new("errorMessage", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __errorMessage
		data[__errorMessage.tag] = service

		__rejected = PBField.new("rejected", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __rejected
		data[__rejected.tag] = service

	var data = {}

	var __selectedVariants: PBField
	func get_selectedVariants() -> Array[CardVariantPreferenceP]:
		return __selectedVariants.value
	func clear_selectedVariants() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__selectedVariants.value = []
	func add_selectedVariants() -> CardVariantPreferenceP:
		var element = CardVariantPreferenceP.new()
		__selectedVariants.value.append(element)
		return element

	var __ownedVariants: PBField
	func get_ownedVariants() -> Array[String]:
		return __ownedVariants.value
	func clear_ownedVariants() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__ownedVariants.value = []
	func add_ownedVariants(value : String) -> void:
		__ownedVariants.value.append(value)

	var __availableVariants: PBField
	func get_availableVariants() -> Array[CardVariantCatalogEntryP]:
		return __availableVariants.value
	func clear_availableVariants() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__availableVariants.value = []
	func add_availableVariants() -> CardVariantCatalogEntryP:
		var element = CardVariantCatalogEntryP.new()
		__availableVariants.value.append(element)
		return element

	var __errorMessage: PBField
	func get_errorMessage() -> String:
		return __errorMessage.value
	func clear_errorMessage() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__errorMessage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_errorMessage(value : String) -> void:
		__errorMessage.value = value

	var __rejected: PBField
	func get_rejected() -> bool:
		return __rejected.value
	func clear_rejected() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__rejected.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_rejected(value : bool) -> void:
		__rejected.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class StoreCatalogResponse:
	func _init():
		var service

		__currencyName = PBField.new("currencyName", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __currencyName
		data[__currencyName.tag] = service

		__currencyBalance = PBField.new("currencyBalance", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __currencyBalance
		data[__currencyBalance.tag] = service

		var __items_default: Array[StoreItemP] = []
		__items = PBField.new("items", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 3, true, __items_default)
		service = PBServiceField.new()
		service.field = __items
		service.func_ref = Callable(self, "add_items")
		data[__items.tag] = service

		var __ownedItemIds_default: Array[String] = []
		__ownedItemIds = PBField.new("ownedItemIds", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 4, true, __ownedItemIds_default)
		service = PBServiceField.new()
		service.field = __ownedItemIds
		data[__ownedItemIds.tag] = service

		__equippedThemeId = PBField.new("equippedThemeId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __equippedThemeId
		data[__equippedThemeId.tag] = service

		__equippedCardBackId = PBField.new("equippedCardBackId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __equippedCardBackId
		data[__equippedCardBackId.tag] = service

		__equippedEmoteId = PBField.new("equippedEmoteId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __equippedEmoteId
		data[__equippedEmoteId.tag] = service

		var __recentReceipts_default: Array[StorePurchaseReceiptP] = []
		__recentReceipts = PBField.new("recentReceipts", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 8, true, __recentReceipts_default)
		service = PBServiceField.new()
		service.field = __recentReceipts
		service.func_ref = Callable(self, "add_recentReceipts")
		data[__recentReceipts.tag] = service

	var data = {}

	var __currencyName: PBField
	func get_currencyName() -> String:
		return __currencyName.value
	func clear_currencyName() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__currencyName.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_currencyName(value : String) -> void:
		__currencyName.value = value

	var __currencyBalance: PBField
	func get_currencyBalance() -> int:
		return __currencyBalance.value
	func clear_currencyBalance() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__currencyBalance.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_currencyBalance(value : int) -> void:
		__currencyBalance.value = value

	var __items: PBField
	func get_items() -> Array[StoreItemP]:
		return __items.value
	func clear_items() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__items.value = []
	func add_items() -> StoreItemP:
		var element = StoreItemP.new()
		__items.value.append(element)
		return element

	var __ownedItemIds: PBField
	func get_ownedItemIds() -> Array[String]:
		return __ownedItemIds.value
	func clear_ownedItemIds() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__ownedItemIds.value = []
	func add_ownedItemIds(value : String) -> void:
		__ownedItemIds.value.append(value)

	var __equippedThemeId: PBField
	func get_equippedThemeId() -> String:
		return __equippedThemeId.value
	func clear_equippedThemeId() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__equippedThemeId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_equippedThemeId(value : String) -> void:
		__equippedThemeId.value = value

	var __equippedCardBackId: PBField
	func get_equippedCardBackId() -> String:
		return __equippedCardBackId.value
	func clear_equippedCardBackId() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__equippedCardBackId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_equippedCardBackId(value : String) -> void:
		__equippedCardBackId.value = value

	var __equippedEmoteId: PBField
	func get_equippedEmoteId() -> String:
		return __equippedEmoteId.value
	func clear_equippedEmoteId() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__equippedEmoteId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_equippedEmoteId(value : String) -> void:
		__equippedEmoteId.value = value

	var __recentReceipts: PBField
	func get_recentReceipts() -> Array[StorePurchaseReceiptP]:
		return __recentReceipts.value
	func clear_recentReceipts() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__recentReceipts.value = []
	func add_recentReceipts() -> StorePurchaseReceiptP:
		var element = StorePurchaseReceiptP.new()
		__recentReceipts.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class PurchaseResult:
	func _init():
		var service

		__status = PBField.new("status", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __status
		data[__status.tag] = service

		__errorMessage = PBField.new("errorMessage", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __errorMessage
		data[__errorMessage.tag] = service

		__item = PBField.new("item", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __item
		service.func_ref = Callable(self, "new_item")
		data[__item.tag] = service

		__receipt = PBField.new("receipt", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __receipt
		service.func_ref = Callable(self, "new_receipt")
		data[__receipt.tag] = service

		__currencyBalance = PBField.new("currencyBalance", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __currencyBalance
		data[__currencyBalance.tag] = service

		var __ownedItemIds_default: Array[String] = []
		__ownedItemIds = PBField.new("ownedItemIds", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 6, true, __ownedItemIds_default)
		service = PBServiceField.new()
		service.field = __ownedItemIds
		data[__ownedItemIds.tag] = service

		__idempotentReplay = PBField.new("idempotentReplay", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __idempotentReplay
		data[__idempotentReplay.tag] = service

	var data = {}

	var __status: PBField
	func get_status():
		return __status.value
	func clear_status() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__status.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_status(value) -> void:
		__status.value = value

	var __errorMessage: PBField
	func get_errorMessage() -> String:
		return __errorMessage.value
	func clear_errorMessage() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__errorMessage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_errorMessage(value : String) -> void:
		__errorMessage.value = value

	var __item: PBField
	func get_item() -> StoreItemP:
		return __item.value
	func clear_item() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__item.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_item() -> StoreItemP:
		__item.value = StoreItemP.new()
		return __item.value

	var __receipt: PBField
	func get_receipt() -> StorePurchaseReceiptP:
		return __receipt.value
	func clear_receipt() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__receipt.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_receipt() -> StorePurchaseReceiptP:
		__receipt.value = StorePurchaseReceiptP.new()
		return __receipt.value

	var __currencyBalance: PBField
	func get_currencyBalance() -> int:
		return __currencyBalance.value
	func clear_currencyBalance() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__currencyBalance.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_currencyBalance(value : int) -> void:
		__currencyBalance.value = value

	var __ownedItemIds: PBField
	func get_ownedItemIds() -> Array[String]:
		return __ownedItemIds.value
	func clear_ownedItemIds() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__ownedItemIds.value = []
	func add_ownedItemIds(value : String) -> void:
		__ownedItemIds.value.append(value)

	var __idempotentReplay: PBField
	func get_idempotentReplay() -> bool:
		return __idempotentReplay.value
	func clear_idempotentReplay() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__idempotentReplay.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_idempotentReplay(value : bool) -> void:
		__idempotentReplay.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class EquipCosmeticResponse:
	func _init():
		var service

		__success = PBField.new("success", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __success
		data[__success.tag] = service

		__errorMessage = PBField.new("errorMessage", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __errorMessage
		data[__errorMessage.tag] = service

		__itemId = PBField.new("itemId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __itemId
		data[__itemId.tag] = service

		__category = PBField.new("category", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __category
		data[__category.tag] = service

		__equippedThemeId = PBField.new("equippedThemeId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __equippedThemeId
		data[__equippedThemeId.tag] = service

		__equippedCardBackId = PBField.new("equippedCardBackId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __equippedCardBackId
		data[__equippedCardBackId.tag] = service

		__equippedEmoteId = PBField.new("equippedEmoteId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __equippedEmoteId
		data[__equippedEmoteId.tag] = service

		__updatedCardVariant = PBField.new("updatedCardVariant", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __updatedCardVariant
		service.func_ref = Callable(self, "new_updatedCardVariant")
		data[__updatedCardVariant.tag] = service

	var data = {}

	var __success: PBField
	func get_success() -> bool:
		return __success.value
	func clear_success() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__success.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_success(value : bool) -> void:
		__success.value = value

	var __errorMessage: PBField
	func get_errorMessage() -> String:
		return __errorMessage.value
	func clear_errorMessage() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__errorMessage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_errorMessage(value : String) -> void:
		__errorMessage.value = value

	var __itemId: PBField
	func get_itemId() -> String:
		return __itemId.value
	func clear_itemId() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__itemId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_itemId(value : String) -> void:
		__itemId.value = value

	var __category: PBField
	func get_category():
		return __category.value
	func clear_category() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__category.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_category(value) -> void:
		__category.value = value

	var __equippedThemeId: PBField
	func get_equippedThemeId() -> String:
		return __equippedThemeId.value
	func clear_equippedThemeId() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__equippedThemeId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_equippedThemeId(value : String) -> void:
		__equippedThemeId.value = value

	var __equippedCardBackId: PBField
	func get_equippedCardBackId() -> String:
		return __equippedCardBackId.value
	func clear_equippedCardBackId() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__equippedCardBackId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_equippedCardBackId(value : String) -> void:
		__equippedCardBackId.value = value

	var __equippedEmoteId: PBField
	func get_equippedEmoteId() -> String:
		return __equippedEmoteId.value
	func clear_equippedEmoteId() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__equippedEmoteId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_equippedEmoteId(value : String) -> void:
		__equippedEmoteId.value = value

	var __updatedCardVariant: PBField
	func get_updatedCardVariant() -> CardVariantPreferenceP:
		return __updatedCardVariant.value
	func clear_updatedCardVariant() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__updatedCardVariant.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_updatedCardVariant() -> CardVariantPreferenceP:
		__updatedCardVariant.value = CardVariantPreferenceP.new()
		return __updatedCardVariant.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class PrivateLobbyUpdate:
	func _init():
		var service

		__lobby = PBField.new("lobby", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __lobby
		service.func_ref = Callable(self, "new_lobby")
		data[__lobby.tag] = service

	var data = {}

	var __lobby: PBField
	func get_lobby() -> PrivateLobbyStateP:
		return __lobby.value
	func clear_lobby() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__lobby.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_lobby() -> PrivateLobbyStateP:
		__lobby.value = PrivateLobbyStateP.new()
		return __lobby.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class JoinSpectateResponse:
	func _init():
		var service

		__success = PBField.new("success", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __success
		data[__success.tag] = service

		__error_message = PBField.new("error_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __error_message
		data[__error_message.tag] = service

		__match_id = PBField.new("match_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __match_id
		data[__match_id.tag] = service

		__room_code = PBField.new("room_code", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __room_code
		data[__room_code.tag] = service

		__game_type = PBField.new("game_type", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __game_type
		data[__game_type.tag] = service

		__game = PBField.new("game", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __game
		service.func_ref = Callable(self, "new_game")
		data[__game.tag] = service

		__series = PBField.new("series", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __series
		service.func_ref = Callable(self, "new_series")
		data[__series.tag] = service

		__spectator_count = PBField.new("spectator_count", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __spectator_count
		data[__spectator_count.tag] = service

		__is_spectator = PBField.new("is_spectator", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __is_spectator
		data[__is_spectator.tag] = service

	var data = {}

	var __success: PBField
	func get_success() -> bool:
		return __success.value
	func clear_success() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__success.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_success(value : bool) -> void:
		__success.value = value

	var __error_message: PBField
	func get_error_message() -> String:
		return __error_message.value
	func clear_error_message() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__error_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_error_message(value : String) -> void:
		__error_message.value = value

	var __match_id: PBField
	func get_match_id() -> String:
		return __match_id.value
	func clear_match_id() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__match_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_match_id(value : String) -> void:
		__match_id.value = value

	var __room_code: PBField
	func get_room_code() -> String:
		return __room_code.value
	func clear_room_code() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__room_code.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_room_code(value : String) -> void:
		__room_code.value = value

	var __game_type: PBField
	func get_game_type():
		return __game_type.value
	func clear_game_type() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__game_type.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_game_type(value) -> void:
		__game_type.value = value

	var __game: PBField
	func get_game() -> GameStateP:
		return __game.value
	func clear_game() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__game.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_game() -> GameStateP:
		__game.value = GameStateP.new()
		return __game.value

	var __series: PBField
	func get_series() -> SeriesStateP:
		return __series.value
	func clear_series() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__series.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_series() -> SeriesStateP:
		__series.value = SeriesStateP.new()
		return __series.value

	var __spectator_count: PBField
	func get_spectator_count() -> int:
		return __spectator_count.value
	func clear_spectator_count() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__spectator_count.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_spectator_count(value : int) -> void:
		__spectator_count.value = value

	var __is_spectator: PBField
	func get_is_spectator() -> bool:
		return __is_spectator.value
	func clear_is_spectator() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__is_spectator.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_is_spectator(value : bool) -> void:
		__is_spectator.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class LogoutResponse:
	func _init():
		var service

		__success = PBField.new("success", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __success
		data[__success.tag] = service

		__status_message = PBField.new("status_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __status_message
		data[__status_message.tag] = service

	var data = {}

	var __success: PBField
	func get_success() -> bool:
		return __success.value
	func clear_success() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__success.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_success(value : bool) -> void:
		__success.value = value

	var __status_message: PBField
	func get_status_message() -> String:
		return __status_message.value
	func clear_status_message() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__status_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_status_message(value : String) -> void:
		__status_message.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class AccountResponse:
	func _init():
		var service

		__success = PBField.new("success", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __success
		data[__success.tag] = service

		__error_message = PBField.new("error_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __error_message
		data[__error_message.tag] = service

		__display_name = PBField.new("display_name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __display_name
		data[__display_name.tag] = service

		__email = PBField.new("email", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __email
		data[__email.tag] = service

		__is_registered = PBField.new("is_registered", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __is_registered
		data[__is_registered.tag] = service

		__session_token = PBField.new("session_token", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __session_token
		data[__session_token.tag] = service

		__session_id = PBField.new("session_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __session_id
		data[__session_id.tag] = service

		var __linked_providers_default: Array[String] = []
		__linked_providers = PBField.new("linked_providers", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 8, true, __linked_providers_default)
		service = PBServiceField.new()
		service.field = __linked_providers
		data[__linked_providers.tag] = service

	var data = {}

	var __success: PBField
	func get_success() -> bool:
		return __success.value
	func clear_success() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__success.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_success(value : bool) -> void:
		__success.value = value

	var __error_message: PBField
	func get_error_message() -> String:
		return __error_message.value
	func clear_error_message() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__error_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_error_message(value : String) -> void:
		__error_message.value = value

	var __display_name: PBField
	func get_display_name() -> String:
		return __display_name.value
	func clear_display_name() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__display_name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_display_name(value : String) -> void:
		__display_name.value = value

	var __email: PBField
	func get_email() -> String:
		return __email.value
	func clear_email() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__email.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_email(value : String) -> void:
		__email.value = value

	var __is_registered: PBField
	func get_is_registered() -> bool:
		return __is_registered.value
	func clear_is_registered() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__is_registered.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_is_registered(value : bool) -> void:
		__is_registered.value = value

	var __session_token: PBField
	func get_session_token() -> String:
		return __session_token.value
	func clear_session_token() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__session_token.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_session_token(value : String) -> void:
		__session_token.value = value

	var __session_id: PBField
	func get_session_id() -> String:
		return __session_id.value
	func clear_session_id() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__session_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_session_id(value : String) -> void:
		__session_id.value = value

	var __linked_providers: PBField
	func get_linked_providers() -> Array[String]:
		return __linked_providers.value
	func clear_linked_providers() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__linked_providers.value = []
	func add_linked_providers(value : String) -> void:
		__linked_providers.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CancelQueueResponse:
	func _init():
		var service

		__cancelled = PBField.new("cancelled", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __cancelled
		data[__cancelled.tag] = service

		__gameType = PBField.new("gameType", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __gameType
		data[__gameType.tag] = service

		__statusMessage = PBField.new("statusMessage", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __statusMessage
		data[__statusMessage.tag] = service

	var data = {}

	var __cancelled: PBField
	func get_cancelled() -> bool:
		return __cancelled.value
	func clear_cancelled() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__cancelled.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_cancelled(value : bool) -> void:
		__cancelled.value = value

	var __gameType: PBField
	func get_gameType():
		return __gameType.value
	func clear_gameType() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__gameType.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_gameType(value) -> void:
		__gameType.value = value

	var __statusMessage: PBField
	func get_statusMessage() -> String:
		return __statusMessage.value
	func clear_statusMessage() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__statusMessage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_statusMessage(value : String) -> void:
		__statusMessage.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class SealedPoolResponse:
	func _init():
		var service

		__pool = PBField.new("pool", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __pool
		service.func_ref = Callable(self, "new_pool")
		data[__pool.tag] = service

		__errorMessage = PBField.new("errorMessage", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __errorMessage
		data[__errorMessage.tag] = service

		__rejected = PBField.new("rejected", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __rejected
		data[__rejected.tag] = service

	var data = {}

	var __pool: PBField
	func get_pool() -> SealedPoolP:
		return __pool.value
	func clear_pool() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__pool.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_pool() -> SealedPoolP:
		__pool.value = SealedPoolP.new()
		return __pool.value

	var __errorMessage: PBField
	func get_errorMessage() -> String:
		return __errorMessage.value
	func clear_errorMessage() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__errorMessage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_errorMessage(value : String) -> void:
		__errorMessage.value = value

	var __rejected: PBField
	func get_rejected() -> bool:
		return __rejected.value
	func clear_rejected() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__rejected.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_rejected(value : bool) -> void:
		__rejected.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class AuthProviderInfoP:
	func _init():
		var service

		__provider_id = PBField.new("provider_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __provider_id
		data[__provider_id.tag] = service

		__display_name = PBField.new("display_name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __display_name
		data[__display_name.tag] = service

		__enabled = PBField.new("enabled", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __enabled
		data[__enabled.tag] = service

		__authorization_url = PBField.new("authorization_url", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __authorization_url
		data[__authorization_url.tag] = service

		__state = PBField.new("state", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __state
		data[__state.tag] = service

		__status_message = PBField.new("status_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __status_message
		data[__status_message.tag] = service

	var data = {}

	var __provider_id: PBField
	func get_provider_id() -> String:
		return __provider_id.value
	func clear_provider_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__provider_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_provider_id(value : String) -> void:
		__provider_id.value = value

	var __display_name: PBField
	func get_display_name() -> String:
		return __display_name.value
	func clear_display_name() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__display_name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_display_name(value : String) -> void:
		__display_name.value = value

	var __enabled: PBField
	func get_enabled() -> bool:
		return __enabled.value
	func clear_enabled() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__enabled.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_enabled(value : bool) -> void:
		__enabled.value = value

	var __authorization_url: PBField
	func get_authorization_url() -> String:
		return __authorization_url.value
	func clear_authorization_url() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__authorization_url.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_authorization_url(value : String) -> void:
		__authorization_url.value = value

	var __state: PBField
	func get_state() -> String:
		return __state.value
	func clear_state() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__state.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_state(value : String) -> void:
		__state.value = value

	var __status_message: PBField
	func get_status_message() -> String:
		return __status_message.value
	func clear_status_message() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__status_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_status_message(value : String) -> void:
		__status_message.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class AuthProvidersResponse:
	func _init():
		var service

		var __providers_default: Array[AuthProviderInfoP] = []
		__providers = PBField.new("providers", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __providers_default)
		service = PBServiceField.new()
		service.field = __providers
		service.func_ref = Callable(self, "add_providers")
		data[__providers.tag] = service

		__guest_enabled = PBField.new("guest_enabled", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __guest_enabled
		data[__guest_enabled.tag] = service

		__email_password_enabled = PBField.new("email_password_enabled", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __email_password_enabled
		data[__email_password_enabled.tag] = service

	var data = {}

	var __providers: PBField
	func get_providers() -> Array[AuthProviderInfoP]:
		return __providers.value
	func clear_providers() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__providers.value = []
	func add_providers() -> AuthProviderInfoP:
		var element = AuthProviderInfoP.new()
		__providers.value.append(element)
		return element

	var __guest_enabled: PBField
	func get_guest_enabled() -> bool:
		return __guest_enabled.value
	func clear_guest_enabled() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__guest_enabled.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_guest_enabled(value : bool) -> void:
		__guest_enabled.value = value

	var __email_password_enabled: PBField
	func get_email_password_enabled() -> bool:
		return __email_password_enabled.value
	func clear_email_password_enabled() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__email_password_enabled.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_email_password_enabled(value : bool) -> void:
		__email_password_enabled.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class ListDecksResponse:
	func _init():
		var service

		var __decks_default: Array[SavedDeckP] = []
		__decks = PBField.new("decks", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __decks_default)
		service = PBServiceField.new()
		service.field = __decks
		service.func_ref = Callable(self, "add_decks")
		data[__decks.tag] = service

		__error_message = PBField.new("error_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __error_message
		data[__error_message.tag] = service

	var data = {}

	var __decks: PBField
	func get_decks() -> Array[SavedDeckP]:
		return __decks.value
	func clear_decks() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__decks.value = []
	func add_decks() -> SavedDeckP:
		var element = SavedDeckP.new()
		__decks.value.append(element)
		return element

	var __error_message: PBField
	func get_error_message() -> String:
		return __error_message.value
	func clear_error_message() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__error_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_error_message(value : String) -> void:
		__error_message.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class SaveDeckResponse:
	func _init():
		var service

		__success = PBField.new("success", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __success
		data[__success.tag] = service

		__error_message = PBField.new("error_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __error_message
		data[__error_message.tag] = service

		__deck = PBField.new("deck", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __deck
		service.func_ref = Callable(self, "new_deck")
		data[__deck.tag] = service

	var data = {}

	var __success: PBField
	func get_success() -> bool:
		return __success.value
	func clear_success() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__success.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_success(value : bool) -> void:
		__success.value = value

	var __error_message: PBField
	func get_error_message() -> String:
		return __error_message.value
	func clear_error_message() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__error_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_error_message(value : String) -> void:
		__error_message.value = value

	var __deck: PBField
	func get_deck() -> SavedDeckP:
		return __deck.value
	func clear_deck() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__deck.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_deck() -> SavedDeckP:
		__deck.value = SavedDeckP.new()
		return __deck.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class DeleteDeckResponse:
	func _init():
		var service

		__success = PBField.new("success", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __success
		data[__success.tag] = service

		__deck_id = PBField.new("deck_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __deck_id
		data[__deck_id.tag] = service

		__error_message = PBField.new("error_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __error_message
		data[__error_message.tag] = service

	var data = {}

	var __success: PBField
	func get_success() -> bool:
		return __success.value
	func clear_success() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__success.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_success(value : bool) -> void:
		__success.value = value

	var __deck_id: PBField
	func get_deck_id() -> String:
		return __deck_id.value
	func clear_deck_id() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__deck_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_deck_id(value : String) -> void:
		__deck_id.value = value

	var __error_message: PBField
	func get_error_message() -> String:
		return __error_message.value
	func clear_error_message() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__error_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_error_message(value : String) -> void:
		__error_message.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class PlayerProfileResponse:
	func _init():
		var service

		__player_id = PBField.new("player_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __player_id
		data[__player_id.tag] = service

		__display_name = PBField.new("display_name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __display_name
		data[__display_name.tag] = service

		__matches_played = PBField.new("matches_played", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __matches_played
		data[__matches_played.tag] = service

		__matches_won = PBField.new("matches_won", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __matches_won
		data[__matches_won.tag] = service

		__matches_lost = PBField.new("matches_lost", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __matches_lost
		data[__matches_lost.tag] = service

		__constructed_rank = PBField.new("constructed_rank", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __constructed_rank
		service.func_ref = Callable(self, "new_constructed_rank")
		data[__constructed_rank.tag] = service

		__draft_rank = PBField.new("draft_rank", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __draft_rank
		service.func_ref = Callable(self, "new_draft_rank")
		data[__draft_rank.tag] = service

		var __faction_stats_default: Array[FactionStatP] = []
		__faction_stats = PBField.new("faction_stats", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 8, true, __faction_stats_default)
		service = PBServiceField.new()
		service.field = __faction_stats
		service.func_ref = Callable(self, "add_faction_stats")
		data[__faction_stats.tag] = service

		__run_trophies = PBField.new("run_trophies", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __run_trophies
		data[__run_trophies.tag] = service

		__total_runs_completed = PBField.new("total_runs_completed", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __total_runs_completed
		data[__total_runs_completed.tag] = service

		__cosmetic_currency_balance = PBField.new("cosmetic_currency_balance", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __cosmetic_currency_balance
		data[__cosmetic_currency_balance.tag] = service

		__tutorial_complete = PBField.new("tutorial_complete", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __tutorial_complete
		data[__tutorial_complete.tag] = service

		__is_registered = PBField.new("is_registered", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __is_registered
		data[__is_registered.tag] = service

		__created_at_epoch_ms = PBField.new("created_at_epoch_ms", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 14, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __created_at_epoch_ms
		data[__created_at_epoch_ms.tag] = service

		var __recent_matches_default: Array[MatchSummaryP] = []
		__recent_matches = PBField.new("recent_matches", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 15, true, __recent_matches_default)
		service = PBServiceField.new()
		service.field = __recent_matches
		service.func_ref = Callable(self, "add_recent_matches")
		data[__recent_matches.tag] = service

	var data = {}

	var __player_id: PBField
	func get_player_id() -> String:
		return __player_id.value
	func clear_player_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__player_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_player_id(value : String) -> void:
		__player_id.value = value

	var __display_name: PBField
	func get_display_name() -> String:
		return __display_name.value
	func clear_display_name() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__display_name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_display_name(value : String) -> void:
		__display_name.value = value

	var __matches_played: PBField
	func get_matches_played() -> int:
		return __matches_played.value
	func clear_matches_played() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__matches_played.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_matches_played(value : int) -> void:
		__matches_played.value = value

	var __matches_won: PBField
	func get_matches_won() -> int:
		return __matches_won.value
	func clear_matches_won() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__matches_won.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_matches_won(value : int) -> void:
		__matches_won.value = value

	var __matches_lost: PBField
	func get_matches_lost() -> int:
		return __matches_lost.value
	func clear_matches_lost() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__matches_lost.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_matches_lost(value : int) -> void:
		__matches_lost.value = value

	var __constructed_rank: PBField
	func get_constructed_rank() -> RankInfoP:
		return __constructed_rank.value
	func clear_constructed_rank() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__constructed_rank.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_constructed_rank() -> RankInfoP:
		__constructed_rank.value = RankInfoP.new()
		return __constructed_rank.value

	var __draft_rank: PBField
	func get_draft_rank() -> RankInfoP:
		return __draft_rank.value
	func clear_draft_rank() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__draft_rank.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_draft_rank() -> RankInfoP:
		__draft_rank.value = RankInfoP.new()
		return __draft_rank.value

	var __faction_stats: PBField
	func get_faction_stats() -> Array[FactionStatP]:
		return __faction_stats.value
	func clear_faction_stats() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__faction_stats.value = []
	func add_faction_stats() -> FactionStatP:
		var element = FactionStatP.new()
		__faction_stats.value.append(element)
		return element

	var __run_trophies: PBField
	func get_run_trophies() -> int:
		return __run_trophies.value
	func clear_run_trophies() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__run_trophies.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_run_trophies(value : int) -> void:
		__run_trophies.value = value

	var __total_runs_completed: PBField
	func get_total_runs_completed() -> int:
		return __total_runs_completed.value
	func clear_total_runs_completed() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__total_runs_completed.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_total_runs_completed(value : int) -> void:
		__total_runs_completed.value = value

	var __cosmetic_currency_balance: PBField
	func get_cosmetic_currency_balance() -> int:
		return __cosmetic_currency_balance.value
	func clear_cosmetic_currency_balance() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__cosmetic_currency_balance.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_cosmetic_currency_balance(value : int) -> void:
		__cosmetic_currency_balance.value = value

	var __tutorial_complete: PBField
	func get_tutorial_complete() -> bool:
		return __tutorial_complete.value
	func clear_tutorial_complete() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__tutorial_complete.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_tutorial_complete(value : bool) -> void:
		__tutorial_complete.value = value

	var __is_registered: PBField
	func get_is_registered() -> bool:
		return __is_registered.value
	func clear_is_registered() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__is_registered.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_is_registered(value : bool) -> void:
		__is_registered.value = value

	var __created_at_epoch_ms: PBField
	func get_created_at_epoch_ms() -> int:
		return __created_at_epoch_ms.value
	func clear_created_at_epoch_ms() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__created_at_epoch_ms.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_created_at_epoch_ms(value : int) -> void:
		__created_at_epoch_ms.value = value

	var __recent_matches: PBField
	func get_recent_matches() -> Array[MatchSummaryP]:
		return __recent_matches.value
	func clear_recent_matches() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__recent_matches.value = []
	func add_recent_matches() -> MatchSummaryP:
		var element = MatchSummaryP.new()
		__recent_matches.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class MatchHistoryResponse:
	func _init():
		var service

		var __matches_default: Array[MatchSummaryP] = []
		__matches = PBField.new("matches", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __matches_default)
		service = PBServiceField.new()
		service.field = __matches
		service.func_ref = Callable(self, "add_matches")
		data[__matches.tag] = service

		__error_message = PBField.new("error_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __error_message
		data[__error_message.tag] = service

	var data = {}

	var __matches: PBField
	func get_matches() -> Array[MatchSummaryP]:
		return __matches.value
	func clear_matches() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__matches.value = []
	func add_matches() -> MatchSummaryP:
		var element = MatchSummaryP.new()
		__matches.value.append(element)
		return element

	var __error_message: PBField
	func get_error_message() -> String:
		return __error_message.value
	func clear_error_message() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__error_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_error_message(value : String) -> void:
		__error_message.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class MatchReplayResponse:
	func _init():
		var service

		__success = PBField.new("success", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __success
		data[__success.tag] = service

		__error_message = PBField.new("error_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __error_message
		data[__error_message.tag] = service

		__match_id = PBField.new("match_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __match_id
		data[__match_id.tag] = service

		__summary = PBField.new("summary", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __summary
		service.func_ref = Callable(self, "new_summary")
		data[__summary.tag] = service

		__player1_id = PBField.new("player1_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __player1_id
		data[__player1_id.tag] = service

		__player1_name = PBField.new("player1_name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __player1_name
		data[__player1_name.tag] = service

		__player2_id = PBField.new("player2_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __player2_id
		data[__player2_id.tag] = service

		__player2_name = PBField.new("player2_name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __player2_name
		data[__player2_name.tag] = service

		__winner_id = PBField.new("winner_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __winner_id
		data[__winner_id.tag] = service

		__total_turns = PBField.new("total_turns", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __total_turns
		data[__total_turns.tag] = service

		__total_frames = PBField.new("total_frames", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __total_frames
		data[__total_frames.tag] = service

		__frame_offset = PBField.new("frame_offset", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __frame_offset
		data[__frame_offset.tag] = service

		var __frames_default: Array[ReplayFrameP] = []
		__frames = PBField.new("frames", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 13, true, __frames_default)
		service = PBServiceField.new()
		service.field = __frames
		service.func_ref = Callable(self, "add_frames")
		data[__frames.tag] = service

	var data = {}

	var __success: PBField
	func get_success() -> bool:
		return __success.value
	func clear_success() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__success.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_success(value : bool) -> void:
		__success.value = value

	var __error_message: PBField
	func get_error_message() -> String:
		return __error_message.value
	func clear_error_message() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__error_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_error_message(value : String) -> void:
		__error_message.value = value

	var __match_id: PBField
	func get_match_id() -> String:
		return __match_id.value
	func clear_match_id() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__match_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_match_id(value : String) -> void:
		__match_id.value = value

	var __summary: PBField
	func get_summary() -> MatchSummaryP:
		return __summary.value
	func clear_summary() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__summary.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_summary() -> MatchSummaryP:
		__summary.value = MatchSummaryP.new()
		return __summary.value

	var __player1_id: PBField
	func get_player1_id() -> String:
		return __player1_id.value
	func clear_player1_id() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__player1_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_player1_id(value : String) -> void:
		__player1_id.value = value

	var __player1_name: PBField
	func get_player1_name() -> String:
		return __player1_name.value
	func clear_player1_name() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__player1_name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_player1_name(value : String) -> void:
		__player1_name.value = value

	var __player2_id: PBField
	func get_player2_id() -> String:
		return __player2_id.value
	func clear_player2_id() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__player2_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_player2_id(value : String) -> void:
		__player2_id.value = value

	var __player2_name: PBField
	func get_player2_name() -> String:
		return __player2_name.value
	func clear_player2_name() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__player2_name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_player2_name(value : String) -> void:
		__player2_name.value = value

	var __winner_id: PBField
	func get_winner_id() -> String:
		return __winner_id.value
	func clear_winner_id() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__winner_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_winner_id(value : String) -> void:
		__winner_id.value = value

	var __total_turns: PBField
	func get_total_turns() -> int:
		return __total_turns.value
	func clear_total_turns() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__total_turns.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_total_turns(value : int) -> void:
		__total_turns.value = value

	var __total_frames: PBField
	func get_total_frames() -> int:
		return __total_frames.value
	func clear_total_frames() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__total_frames.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_total_frames(value : int) -> void:
		__total_frames.value = value

	var __frame_offset: PBField
	func get_frame_offset() -> int:
		return __frame_offset.value
	func clear_frame_offset() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__frame_offset.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_frame_offset(value : int) -> void:
		__frame_offset.value = value

	var __frames: PBField
	func get_frames() -> Array[ReplayFrameP]:
		return __frames.value
	func clear_frames() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__frames.value = []
	func add_frames() -> ReplayFrameP:
		var element = ReplayFrameP.new()
		__frames.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class ServerMessage:
	func _init():
		var service

		__loginResponse = PBField.new("loginResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __loginResponse
		service.func_ref = Callable(self, "new_loginResponse")
		data[__loginResponse.tag] = service

		__newGame = PBField.new("newGame", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __newGame
		service.func_ref = Callable(self, "new_newGame")
		data[__newGame.tag] = service

		__newDraft = PBField.new("newDraft", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __newDraft
		service.func_ref = Callable(self, "new_newDraft")
		data[__newDraft.tag] = service

		__getCollectionResponse = PBField.new("getCollectionResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __getCollectionResponse
		service.func_ref = Callable(self, "new_getCollectionResponse")
		data[__getCollectionResponse.tag] = service

		__runStateUpdate = PBField.new("runStateUpdate", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __runStateUpdate
		service.func_ref = Callable(self, "new_runStateUpdate")
		data[__runStateUpdate.tag] = service

		__activeRunsResponse = PBField.new("activeRunsResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __activeRunsResponse
		service.func_ref = Callable(self, "new_activeRunsResponse")
		data[__activeRunsResponse.tag] = service

		__cardVariantsResponse = PBField.new("cardVariantsResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __cardVariantsResponse
		service.func_ref = Callable(self, "new_cardVariantsResponse")
		data[__cardVariantsResponse.tag] = service

		__storeCatalogResponse = PBField.new("storeCatalogResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __storeCatalogResponse
		service.func_ref = Callable(self, "new_storeCatalogResponse")
		data[__storeCatalogResponse.tag] = service

		__purchaseResult = PBField.new("purchaseResult", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __purchaseResult
		service.func_ref = Callable(self, "new_purchaseResult")
		data[__purchaseResult.tag] = service

		__equipCosmeticResponse = PBField.new("equipCosmeticResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __equipCosmeticResponse
		service.func_ref = Callable(self, "new_equipCosmeticResponse")
		data[__equipCosmeticResponse.tag] = service

		__privateLobbyUpdate = PBField.new("privateLobbyUpdate", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __privateLobbyUpdate
		service.func_ref = Callable(self, "new_privateLobbyUpdate")
		data[__privateLobbyUpdate.tag] = service

		__joinSpectateResponse = PBField.new("joinSpectateResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __joinSpectateResponse
		service.func_ref = Callable(self, "new_joinSpectateResponse")
		data[__joinSpectateResponse.tag] = service

		__logoutResponse = PBField.new("logoutResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __logoutResponse
		service.func_ref = Callable(self, "new_logoutResponse")
		data[__logoutResponse.tag] = service

		__accountResponse = PBField.new("accountResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 14, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __accountResponse
		service.func_ref = Callable(self, "new_accountResponse")
		data[__accountResponse.tag] = service

		__cancelQueueResponse = PBField.new("cancelQueueResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 15, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __cancelQueueResponse
		service.func_ref = Callable(self, "new_cancelQueueResponse")
		data[__cancelQueueResponse.tag] = service

		__sealedPoolResponse = PBField.new("sealedPoolResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 16, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __sealedPoolResponse
		service.func_ref = Callable(self, "new_sealedPoolResponse")
		data[__sealedPoolResponse.tag] = service

		__authProvidersResponse = PBField.new("authProvidersResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 17, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __authProvidersResponse
		service.func_ref = Callable(self, "new_authProvidersResponse")
		data[__authProvidersResponse.tag] = service

		__listDecksResponse = PBField.new("listDecksResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 18, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __listDecksResponse
		service.func_ref = Callable(self, "new_listDecksResponse")
		data[__listDecksResponse.tag] = service

		__saveDeckResponse = PBField.new("saveDeckResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 19, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __saveDeckResponse
		service.func_ref = Callable(self, "new_saveDeckResponse")
		data[__saveDeckResponse.tag] = service

		__deleteDeckResponse = PBField.new("deleteDeckResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 20, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __deleteDeckResponse
		service.func_ref = Callable(self, "new_deleteDeckResponse")
		data[__deleteDeckResponse.tag] = service

		__playerProfileResponse = PBField.new("playerProfileResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 21, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __playerProfileResponse
		service.func_ref = Callable(self, "new_playerProfileResponse")
		data[__playerProfileResponse.tag] = service

		__matchHistoryResponse = PBField.new("matchHistoryResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 22, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __matchHistoryResponse
		service.func_ref = Callable(self, "new_matchHistoryResponse")
		data[__matchHistoryResponse.tag] = service

		__matchReplayResponse = PBField.new("matchReplayResponse", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 23, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __matchReplayResponse
		service.func_ref = Callable(self, "new_matchReplayResponse")
		data[__matchReplayResponse.tag] = service

	var data = {}

	var __loginResponse: PBField
	func has_loginResponse() -> bool:
		return data[1].state == PB_SERVICE_STATE.FILLED
	func get_loginResponse() -> LoginResponse:
		return __loginResponse.value
	func clear_loginResponse() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_loginResponse() -> LoginResponse:
		data[1].state = PB_SERVICE_STATE.FILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__loginResponse.value = LoginResponse.new()
		return __loginResponse.value

	var __newGame: PBField
	func has_newGame() -> bool:
		return data[2].state == PB_SERVICE_STATE.FILLED
	func get_newGame() -> NewGame:
		return __newGame.value
	func clear_newGame() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_newGame() -> NewGame:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		data[2].state = PB_SERVICE_STATE.FILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = NewGame.new()
		return __newGame.value

	var __newDraft: PBField
	func has_newDraft() -> bool:
		return data[3].state == PB_SERVICE_STATE.FILLED
	func get_newDraft() -> NewDraft:
		return __newDraft.value
	func clear_newDraft() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_newDraft() -> NewDraft:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		data[3].state = PB_SERVICE_STATE.FILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = NewDraft.new()
		return __newDraft.value

	var __getCollectionResponse: PBField
	func has_getCollectionResponse() -> bool:
		return data[4].state == PB_SERVICE_STATE.FILLED
	func get_getCollectionResponse() -> GetCollectionResponse:
		return __getCollectionResponse.value
	func clear_getCollectionResponse() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_getCollectionResponse() -> GetCollectionResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		data[4].state = PB_SERVICE_STATE.FILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = GetCollectionResponse.new()
		return __getCollectionResponse.value

	var __runStateUpdate: PBField
	func has_runStateUpdate() -> bool:
		return data[5].state == PB_SERVICE_STATE.FILLED
	func get_runStateUpdate() -> RunStateUpdate:
		return __runStateUpdate.value
	func clear_runStateUpdate() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_runStateUpdate() -> RunStateUpdate:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		data[5].state = PB_SERVICE_STATE.FILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = RunStateUpdate.new()
		return __runStateUpdate.value

	var __activeRunsResponse: PBField
	func has_activeRunsResponse() -> bool:
		return data[6].state == PB_SERVICE_STATE.FILLED
	func get_activeRunsResponse() -> ActiveRunsResponse:
		return __activeRunsResponse.value
	func clear_activeRunsResponse() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_activeRunsResponse() -> ActiveRunsResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		data[6].state = PB_SERVICE_STATE.FILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = ActiveRunsResponse.new()
		return __activeRunsResponse.value

	var __cardVariantsResponse: PBField
	func has_cardVariantsResponse() -> bool:
		return data[7].state == PB_SERVICE_STATE.FILLED
	func get_cardVariantsResponse() -> CardVariantsResponse:
		return __cardVariantsResponse.value
	func clear_cardVariantsResponse() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_cardVariantsResponse() -> CardVariantsResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		data[7].state = PB_SERVICE_STATE.FILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = CardVariantsResponse.new()
		return __cardVariantsResponse.value

	var __storeCatalogResponse: PBField
	func has_storeCatalogResponse() -> bool:
		return data[8].state == PB_SERVICE_STATE.FILLED
	func get_storeCatalogResponse() -> StoreCatalogResponse:
		return __storeCatalogResponse.value
	func clear_storeCatalogResponse() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_storeCatalogResponse() -> StoreCatalogResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		data[8].state = PB_SERVICE_STATE.FILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = StoreCatalogResponse.new()
		return __storeCatalogResponse.value

	var __purchaseResult: PBField
	func has_purchaseResult() -> bool:
		return data[9].state == PB_SERVICE_STATE.FILLED
	func get_purchaseResult() -> PurchaseResult:
		return __purchaseResult.value
	func clear_purchaseResult() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_purchaseResult() -> PurchaseResult:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		data[9].state = PB_SERVICE_STATE.FILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = PurchaseResult.new()
		return __purchaseResult.value

	var __equipCosmeticResponse: PBField
	func has_equipCosmeticResponse() -> bool:
		return data[10].state == PB_SERVICE_STATE.FILLED
	func get_equipCosmeticResponse() -> EquipCosmeticResponse:
		return __equipCosmeticResponse.value
	func clear_equipCosmeticResponse() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_equipCosmeticResponse() -> EquipCosmeticResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		data[10].state = PB_SERVICE_STATE.FILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = EquipCosmeticResponse.new()
		return __equipCosmeticResponse.value

	var __privateLobbyUpdate: PBField
	func has_privateLobbyUpdate() -> bool:
		return data[11].state == PB_SERVICE_STATE.FILLED
	func get_privateLobbyUpdate() -> PrivateLobbyUpdate:
		return __privateLobbyUpdate.value
	func clear_privateLobbyUpdate() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_privateLobbyUpdate() -> PrivateLobbyUpdate:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		data[11].state = PB_SERVICE_STATE.FILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = PrivateLobbyUpdate.new()
		return __privateLobbyUpdate.value

	var __joinSpectateResponse: PBField
	func has_joinSpectateResponse() -> bool:
		return data[12].state == PB_SERVICE_STATE.FILLED
	func get_joinSpectateResponse() -> JoinSpectateResponse:
		return __joinSpectateResponse.value
	func clear_joinSpectateResponse() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_joinSpectateResponse() -> JoinSpectateResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		data[12].state = PB_SERVICE_STATE.FILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = JoinSpectateResponse.new()
		return __joinSpectateResponse.value

	var __logoutResponse: PBField
	func has_logoutResponse() -> bool:
		return data[13].state == PB_SERVICE_STATE.FILLED
	func get_logoutResponse() -> LogoutResponse:
		return __logoutResponse.value
	func clear_logoutResponse() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_logoutResponse() -> LogoutResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		data[13].state = PB_SERVICE_STATE.FILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = LogoutResponse.new()
		return __logoutResponse.value

	var __accountResponse: PBField
	func has_accountResponse() -> bool:
		return data[14].state == PB_SERVICE_STATE.FILLED
	func get_accountResponse() -> AccountResponse:
		return __accountResponse.value
	func clear_accountResponse() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_accountResponse() -> AccountResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		data[14].state = PB_SERVICE_STATE.FILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = AccountResponse.new()
		return __accountResponse.value

	var __cancelQueueResponse: PBField
	func has_cancelQueueResponse() -> bool:
		return data[15].state == PB_SERVICE_STATE.FILLED
	func get_cancelQueueResponse() -> CancelQueueResponse:
		return __cancelQueueResponse.value
	func clear_cancelQueueResponse() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_cancelQueueResponse() -> CancelQueueResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		data[15].state = PB_SERVICE_STATE.FILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = CancelQueueResponse.new()
		return __cancelQueueResponse.value

	var __sealedPoolResponse: PBField
	func has_sealedPoolResponse() -> bool:
		return data[16].state == PB_SERVICE_STATE.FILLED
	func get_sealedPoolResponse() -> SealedPoolResponse:
		return __sealedPoolResponse.value
	func clear_sealedPoolResponse() -> void:
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_sealedPoolResponse() -> SealedPoolResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		data[16].state = PB_SERVICE_STATE.FILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = SealedPoolResponse.new()
		return __sealedPoolResponse.value

	var __authProvidersResponse: PBField
	func has_authProvidersResponse() -> bool:
		return data[17].state == PB_SERVICE_STATE.FILLED
	func get_authProvidersResponse() -> AuthProvidersResponse:
		return __authProvidersResponse.value
	func clear_authProvidersResponse() -> void:
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_authProvidersResponse() -> AuthProvidersResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		data[17].state = PB_SERVICE_STATE.FILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = AuthProvidersResponse.new()
		return __authProvidersResponse.value

	var __listDecksResponse: PBField
	func has_listDecksResponse() -> bool:
		return data[18].state == PB_SERVICE_STATE.FILLED
	func get_listDecksResponse() -> ListDecksResponse:
		return __listDecksResponse.value
	func clear_listDecksResponse() -> void:
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_listDecksResponse() -> ListDecksResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		data[18].state = PB_SERVICE_STATE.FILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = ListDecksResponse.new()
		return __listDecksResponse.value

	var __saveDeckResponse: PBField
	func has_saveDeckResponse() -> bool:
		return data[19].state == PB_SERVICE_STATE.FILLED
	func get_saveDeckResponse() -> SaveDeckResponse:
		return __saveDeckResponse.value
	func clear_saveDeckResponse() -> void:
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_saveDeckResponse() -> SaveDeckResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		data[19].state = PB_SERVICE_STATE.FILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = SaveDeckResponse.new()
		return __saveDeckResponse.value

	var __deleteDeckResponse: PBField
	func has_deleteDeckResponse() -> bool:
		return data[20].state == PB_SERVICE_STATE.FILLED
	func get_deleteDeckResponse() -> DeleteDeckResponse:
		return __deleteDeckResponse.value
	func clear_deleteDeckResponse() -> void:
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_deleteDeckResponse() -> DeleteDeckResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		data[20].state = PB_SERVICE_STATE.FILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DeleteDeckResponse.new()
		return __deleteDeckResponse.value

	var __playerProfileResponse: PBField
	func has_playerProfileResponse() -> bool:
		return data[21].state == PB_SERVICE_STATE.FILLED
	func get_playerProfileResponse() -> PlayerProfileResponse:
		return __playerProfileResponse.value
	func clear_playerProfileResponse() -> void:
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_playerProfileResponse() -> PlayerProfileResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		data[21].state = PB_SERVICE_STATE.FILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = PlayerProfileResponse.new()
		return __playerProfileResponse.value

	var __matchHistoryResponse: PBField
	func has_matchHistoryResponse() -> bool:
		return data[22].state == PB_SERVICE_STATE.FILLED
	func get_matchHistoryResponse() -> MatchHistoryResponse:
		return __matchHistoryResponse.value
	func clear_matchHistoryResponse() -> void:
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_matchHistoryResponse() -> MatchHistoryResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		data[22].state = PB_SERVICE_STATE.FILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = MatchHistoryResponse.new()
		return __matchHistoryResponse.value

	var __matchReplayResponse: PBField
	func has_matchReplayResponse() -> bool:
		return data[23].state == PB_SERVICE_STATE.FILLED
	func get_matchReplayResponse() -> MatchReplayResponse:
		return __matchReplayResponse.value
	func clear_matchReplayResponse() -> void:
		data[23].state = PB_SERVICE_STATE.UNFILLED
		__matchReplayResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_matchReplayResponse() -> MatchReplayResponse:
		__loginResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__newGame.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__newDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__getCollectionResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__runStateUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__activeRunsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardVariantsResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__storeCatalogResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__purchaseResult.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__equipCosmeticResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__privateLobbyUpdate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__joinSpectateResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__logoutResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__accountResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__cancelQueueResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__sealedPoolResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__authProvidersResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__listDecksResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__saveDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__deleteDeckResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__playerProfileResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__matchHistoryResponse.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[22].state = PB_SERVICE_STATE.UNFILLED
		data[23].state = PB_SERVICE_STATE.FILLED
		__matchReplayResponse.value = MatchReplayResponse.new()
		return __matchReplayResponse.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum Phase {
	NOPHASE = 0,
	REDRAW = 1,
	BEGIN = 2,
	MAIN_BEFORE = 3,
	ATTACK = 4,
	ATTACK_PLAY = 5,
	BLOCK = 6,
	BLOCK_PLAY = 7,
	MAIN_AFTER = 8,
	END = 9
}

enum SelectFromType {
	NOTYPE = 0,
	LIST = 1,
	HAND = 3,
	PLAY = 4,
	DISCARD_PILE = 5,
	STACK = 6
}

enum GameType {
	NOGAME = 0,
	BO1_CONSTRUCTED = 1,
	P2_DRAFT = 2,
	P2_DRAFT_GAME = 3,
	AI_BO1_CONSTRUCTED = 4,
	AI_VS_AI = 5,
	AI_DRAFT = 6,
	AI_DRAFT_GAME = 7,
	TUTORIAL = 8,
	BO3_CONSTRUCTED = 9,
	AI_BO3_CONSTRUCTED = 10,
	P2_BO3_DRAFT_GAME = 11,
	AI_BO3_DRAFT_GAME = 12,
	SEALED_BO1 = 13,
	SEALED_BO3 = 14,
	AI_SEALED_BO1 = 15,
	AI_SEALED_BO3 = 16
}

enum CardFormat {
	CARD_FORMAT_UNSPECIFIED = 0,
	CARD_FORMAT_EXPANDED_ALL = 1,
	CARD_FORMAT_SET1_STANDARD = 2
}

enum AiDifficulty {
	AI_DIFFICULTY_UNSPECIFIED = 0,
	AI_DIFFICULTY_NOVICE = 1,
	AI_DIFFICULTY_STANDARD = 2,
	AI_DIFFICULTY_TACTICAL = 3
}

class Table:
	func _init():
		var service

		__id = PBField.new("id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __id
		data[__id.tag] = service

		__creator = PBField.new("creator", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __creator
		data[__creator.tag] = service

		__opponent = PBField.new("opponent", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __opponent
		data[__opponent.tag] = service

	var data = {}

	var __id: PBField
	func get_id() -> String:
		return __id.value
	func clear_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_id(value : String) -> void:
		__id.value = value

	var __creator: PBField
	func get_creator() -> String:
		return __creator.value
	func clear_creator() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__creator.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_creator(value : String) -> void:
		__creator.value = value

	var __opponent: PBField
	func get_opponent() -> String:
		return __opponent.value
	func clear_opponent() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__opponent.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_opponent(value : String) -> void:
		__opponent.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum Knowledge {
	NONE = 0,
	PURPLE = 1,
	GREEN = 2,
	RED = 3,
	BLUE = 4,
	YELLOW = 5
}

class KnowledgeGroup:
	func _init():
		var service

		__knowledge = PBField.new("knowledge", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __knowledge
		data[__knowledge.tag] = service

		__count = PBField.new("count", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __count
		data[__count.tag] = service

	var data = {}

	var __knowledge: PBField
	func get_knowledge():
		return __knowledge.value
	func clear_knowledge() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__knowledge.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_knowledge(value) -> void:
		__knowledge.value = value

	var __count: PBField
	func get_count() -> int:
		return __count.value
	func clear_count() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__count.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_count(value : int) -> void:
		__count.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CounterGroup:
	func _init():
		var service

		__count = PBField.new("count", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __count
		data[__count.tag] = service

		__name = PBField.new("name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __name
		data[__name.tag] = service

	var data = {}

	var __count: PBField
	func get_count() -> int:
		return __count.value
	func clear_count() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__count.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_count(value : int) -> void:
		__count.value = value

	var __name: PBField
	func get_name() -> String:
		return __name.value
	func clear_name() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_name(value : String) -> void:
		__name.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class KeywordP:
	func _init():
		var service

		__name = PBField.new("name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __name
		data[__name.tag] = service

		__value = PBField.new("value", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __value
		data[__value.tag] = service

	var data = {}

	var __name: PBField
	func get_name() -> String:
		return __name.value
	func clear_name() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_name(value : String) -> void:
		__name.value = value

	var __value: PBField
	func get_value() -> int:
		return __value.value
	func clear_value() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__value.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_value(value : int) -> void:
		__value.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class Blocker:
	func _init():
		var service

		__blockerId = PBField.new("blockerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __blockerId
		data[__blockerId.tag] = service

		var __possibleBlockTargets_default: Array[String] = []
		__possibleBlockTargets = PBField.new("possibleBlockTargets", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 2, true, __possibleBlockTargets_default)
		service = PBServiceField.new()
		service.field = __possibleBlockTargets
		data[__possibleBlockTargets.tag] = service

	var data = {}

	var __blockerId: PBField
	func get_blockerId() -> String:
		return __blockerId.value
	func clear_blockerId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__blockerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_blockerId(value : String) -> void:
		__blockerId.value = value

	var __possibleBlockTargets: PBField
	func get_possibleBlockTargets() -> Array[String]:
		return __possibleBlockTargets.value
	func clear_possibleBlockTargets() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__possibleBlockTargets.value = []
	func add_possibleBlockTargets(value : String) -> void:
		__possibleBlockTargets.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class Attacker:
	func _init():
		var service

		__attackerId = PBField.new("attackerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __attackerId
		data[__attackerId.tag] = service

		var __possibleAttackTargets_default: Array[String] = []
		__possibleAttackTargets = PBField.new("possibleAttackTargets", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 2, true, __possibleAttackTargets_default)
		service = PBServiceField.new()
		service.field = __possibleAttackTargets
		data[__possibleAttackTargets.tag] = service

	var data = {}

	var __attackerId: PBField
	func get_attackerId() -> String:
		return __attackerId.value
	func clear_attackerId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__attackerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_attackerId(value : String) -> void:
		__attackerId.value = value

	var __possibleAttackTargets: PBField
	func get_possibleAttackTargets() -> Array[String]:
		return __possibleAttackTargets.value
	func clear_possibleAttackTargets() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__possibleAttackTargets.value = []
	func add_possibleAttackTargets(value : String) -> void:
		__possibleAttackTargets.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class AttackerAssignment:
	func _init():
		var service

		__attackerId = PBField.new("attackerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __attackerId
		data[__attackerId.tag] = service

		__attacksTo = PBField.new("attacksTo", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __attacksTo
		data[__attacksTo.tag] = service

	var data = {}

	var __attackerId: PBField
	func get_attackerId() -> String:
		return __attackerId.value
	func clear_attackerId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__attackerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_attackerId(value : String) -> void:
		__attackerId.value = value

	var __attacksTo: PBField
	func get_attacksTo() -> String:
		return __attacksTo.value
	func clear_attacksTo() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__attacksTo.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_attacksTo(value : String) -> void:
		__attacksTo.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class BlockerAssignment:
	func _init():
		var service

		__blockerId = PBField.new("blockerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __blockerId
		data[__blockerId.tag] = service

		__blockedBy = PBField.new("blockedBy", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __blockedBy
		data[__blockedBy.tag] = service

	var data = {}

	var __blockerId: PBField
	func get_blockerId() -> String:
		return __blockerId.value
	func clear_blockerId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__blockerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_blockerId(value : String) -> void:
		__blockerId.value = value

	var __blockedBy: PBField
	func get_blockedBy() -> String:
		return __blockedBy.value
	func clear_blockedBy() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__blockedBy.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_blockedBy(value : String) -> void:
		__blockedBy.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class DamageAssignment:
	func _init():
		var service

		__targetId = PBField.new("targetId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __targetId
		data[__targetId.tag] = service

		__damage = PBField.new("damage", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __damage
		data[__damage.tag] = service

	var data = {}

	var __targetId: PBField
	func get_targetId() -> String:
		return __targetId.value
	func clear_targetId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__targetId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_targetId(value : String) -> void:
		__targetId.value = value

	var __damage: PBField
	func get_damage() -> int:
		return __damage.value
	func clear_damage() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__damage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_damage(value : int) -> void:
		__damage.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class TargetSelection:
	func _init():
		var service

		__id = PBField.new("id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __id
		data[__id.tag] = service

		var __targets_default: Array[String] = []
		__targets = PBField.new("targets", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 2, true, __targets_default)
		service = PBServiceField.new()
		service.field = __targets
		data[__targets.tag] = service

	var data = {}

	var __id: PBField
	func get_id() -> String:
		return __id.value
	func clear_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_id(value : String) -> void:
		__id.value = value

	var __targets: PBField
	func get_targets() -> Array[String]:
		return __targets.value
	func clear_targets() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__targets.value = []
	func add_targets(value : String) -> void:
		__targets.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class Combat:
	func _init():
		var service

		__health = PBField.new("health", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __health
		data[__health.tag] = service

		__shield = PBField.new("shield", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __shield
		data[__shield.tag] = service

		__attack = PBField.new("attack", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __attack
		data[__attack.tag] = service

		__deploying = PBField.new("deploying", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __deploying
		data[__deploying.tag] = service

		__blockedAttacker = PBField.new("blockedAttacker", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __blockedAttacker
		data[__blockedAttacker.tag] = service

		__attackTarget = PBField.new("attackTarget", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __attackTarget
		data[__attackTarget.tag] = service

		var __combatAbilities_default: Array[String] = []
		__combatAbilities = PBField.new("combatAbilities", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 7, true, __combatAbilities_default)
		service = PBServiceField.new()
		service.field = __combatAbilities
		data[__combatAbilities.tag] = service

		var __possibleBlockTargets_default: Array[String] = []
		__possibleBlockTargets = PBField.new("possibleBlockTargets", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 8, true, __possibleBlockTargets_default)
		service = PBServiceField.new()
		service.field = __possibleBlockTargets
		data[__possibleBlockTargets.tag] = service

	var data = {}

	var __health: PBField
	func get_health() -> int:
		return __health.value
	func clear_health() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__health.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_health(value : int) -> void:
		__health.value = value

	var __shield: PBField
	func get_shield() -> int:
		return __shield.value
	func clear_shield() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__shield.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_shield(value : int) -> void:
		__shield.value = value

	var __attack: PBField
	func get_attack() -> int:
		return __attack.value
	func clear_attack() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__attack.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_attack(value : int) -> void:
		__attack.value = value

	var __deploying: PBField
	func get_deploying() -> bool:
		return __deploying.value
	func clear_deploying() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__deploying.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_deploying(value : bool) -> void:
		__deploying.value = value

	var __blockedAttacker: PBField
	func get_blockedAttacker() -> String:
		return __blockedAttacker.value
	func clear_blockedAttacker() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__blockedAttacker.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_blockedAttacker(value : String) -> void:
		__blockedAttacker.value = value

	var __attackTarget: PBField
	func get_attackTarget() -> String:
		return __attackTarget.value
	func clear_attackTarget() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__attackTarget.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_attackTarget(value : String) -> void:
		__attackTarget.value = value

	var __combatAbilities: PBField
	func get_combatAbilities() -> Array[String]:
		return __combatAbilities.value
	func clear_combatAbilities() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__combatAbilities.value = []
	func add_combatAbilities(value : String) -> void:
		__combatAbilities.value.append(value)

	var __possibleBlockTargets: PBField
	func get_possibleBlockTargets() -> Array[String]:
		return __possibleBlockTargets.value
	func clear_possibleBlockTargets() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__possibleBlockTargets.value = []
	func add_possibleBlockTargets(value : String) -> void:
		__possibleBlockTargets.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class PlayableP:
	func _init():
		var service

		__cost = PBField.new("cost", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __cost
		data[__cost.tag] = service

		var __knowledgeCost_default: Array[KnowledgeGroup] = []
		__knowledgeCost = PBField.new("knowledgeCost", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 2, true, __knowledgeCost_default)
		service = PBServiceField.new()
		service.field = __knowledgeCost
		service.func_ref = Callable(self, "add_knowledgeCost")
		data[__knowledgeCost.tag] = service

		__canPlay = PBField.new("canPlay", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __canPlay
		data[__canPlay.tag] = service

		var __playTargets_default: Array[Targeting] = []
		__playTargets = PBField.new("playTargets", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 4, true, __playTargets_default)
		service = PBServiceField.new()
		service.field = __playTargets
		service.func_ref = Callable(self, "add_playTargets")
		data[__playTargets.tag] = service

	var data = {}

	var __cost: PBField
	func get_cost() -> String:
		return __cost.value
	func clear_cost() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__cost.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_cost(value : String) -> void:
		__cost.value = value

	var __knowledgeCost: PBField
	func get_knowledgeCost() -> Array[KnowledgeGroup]:
		return __knowledgeCost.value
	func clear_knowledgeCost() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__knowledgeCost.value = []
	func add_knowledgeCost() -> KnowledgeGroup:
		var element = KnowledgeGroup.new()
		__knowledgeCost.value.append(element)
		return element

	var __canPlay: PBField
	func get_canPlay() -> bool:
		return __canPlay.value
	func clear_canPlay() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__canPlay.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_canPlay(value : bool) -> void:
		__canPlay.value = value

	var __playTargets: PBField
	func get_playTargets() -> Array[Targeting]:
		return __playTargets.value
	func clear_playTargets() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__playTargets.value = []
	func add_playTargets() -> Targeting:
		var element = Targeting.new()
		__playTargets.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class StudiableP:
	func _init():
		var service

		__canStudy = PBField.new("canStudy", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __canStudy
		data[__canStudy.tag] = service

		__studied = PBField.new("studied", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __studied
		data[__studied.tag] = service

	var data = {}

	var __canStudy: PBField
	func get_canStudy() -> bool:
		return __canStudy.value
	func clear_canStudy() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__canStudy.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_canStudy(value : bool) -> void:
		__canStudy.value = value

	var __studied: PBField
	func get_studied() -> bool:
		return __studied.value
	func clear_studied() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__studied.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_studied(value : bool) -> void:
		__studied.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class ActivatableP:
	func _init():
		var service

		__canActivate = PBField.new("canActivate", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __canActivate
		data[__canActivate.tag] = service

		var __activateTargets_default: Array[TargetingAbility] = []
		__activateTargets = PBField.new("activateTargets", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 2, true, __activateTargets_default)
		service = PBServiceField.new()
		service.field = __activateTargets
		service.func_ref = Callable(self, "add_activateTargets")
		data[__activateTargets.tag] = service

	var data = {}

	var __canActivate: PBField
	func get_canActivate() -> bool:
		return __canActivate.value
	func clear_canActivate() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__canActivate.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_canActivate(value : bool) -> void:
		__canActivate.value = value

	var __activateTargets: PBField
	func get_activateTargets() -> Array[TargetingAbility]:
		return __activateTargets.value
	func clear_activateTargets() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__activateTargets.value = []
	func add_activateTargets() -> TargetingAbility:
		var element = TargetingAbility.new()
		__activateTargets.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class DamagableP:
	func _init():
		var service

		__canAttack = PBField.new("canAttack", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __canAttack
		data[__canAttack.tag] = service

		__canBlock = PBField.new("canBlock", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __canBlock
		data[__canBlock.tag] = service

		__combat = PBField.new("combat", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __combat
		service.func_ref = Callable(self, "new_combat")
		data[__combat.tag] = service

	var data = {}

	var __canAttack: PBField
	func get_canAttack() -> bool:
		return __canAttack.value
	func clear_canAttack() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__canAttack.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_canAttack(value : bool) -> void:
		__canAttack.value = value

	var __canBlock: PBField
	func get_canBlock() -> bool:
		return __canBlock.value
	func clear_canBlock() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__canBlock.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_canBlock(value : bool) -> void:
		__canBlock.value = value

	var __combat: PBField
	func get_combat() -> Combat:
		return __combat.value
	func clear_combat() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__combat.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_combat() -> Combat:
		__combat.value = Combat.new()
		return __combat.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class TriggeringP:
	func _init():
		var service

	var data = {}

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class AttachableP:
	func _init():
		var service

	var data = {}

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class TransformingP:
	func _init():
		var service

		__sourceFormId = PBField.new("sourceFormId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __sourceFormId
		data[__sourceFormId.tag] = service

		__destinationFormId = PBField.new("destinationFormId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __destinationFormId
		data[__destinationFormId.tag] = service

		__transformed = PBField.new("transformed", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __transformed
		data[__transformed.tag] = service

	var data = {}

	var __sourceFormId: PBField
	func get_sourceFormId() -> String:
		return __sourceFormId.value
	func clear_sourceFormId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__sourceFormId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_sourceFormId(value : String) -> void:
		__sourceFormId.value = value

	var __destinationFormId: PBField
	func get_destinationFormId() -> String:
		return __destinationFormId.value
	func clear_destinationFormId() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__destinationFormId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_destinationFormId(value : String) -> void:
		__destinationFormId.value = value

	var __transformed: PBField
	func get_transformed() -> bool:
		return __transformed.value
	func clear_transformed() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__transformed.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_transformed(value : bool) -> void:
		__transformed.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class Targeting:
	func _init():
		var service

		__id = PBField.new("id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __id
		data[__id.tag] = service

		var __possibleTargets_default: Array[String] = []
		__possibleTargets = PBField.new("possibleTargets", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 2, true, __possibleTargets_default)
		service = PBServiceField.new()
		service.field = __possibleTargets
		data[__possibleTargets.tag] = service

		__minTargets = PBField.new("minTargets", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __minTargets
		data[__minTargets.tag] = service

		__maxTargets = PBField.new("maxTargets", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __maxTargets
		data[__maxTargets.tag] = service

		__targetMessage = PBField.new("targetMessage", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __targetMessage
		data[__targetMessage.tag] = service

		__targetingZone = PBField.new("targetingZone", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __targetingZone
		data[__targetingZone.tag] = service

	var data = {}

	var __id: PBField
	func get_id() -> String:
		return __id.value
	func clear_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_id(value : String) -> void:
		__id.value = value

	var __possibleTargets: PBField
	func get_possibleTargets() -> Array[String]:
		return __possibleTargets.value
	func clear_possibleTargets() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__possibleTargets.value = []
	func add_possibleTargets(value : String) -> void:
		__possibleTargets.value.append(value)

	var __minTargets: PBField
	func get_minTargets() -> int:
		return __minTargets.value
	func clear_minTargets() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__minTargets.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_minTargets(value : int) -> void:
		__minTargets.value = value

	var __maxTargets: PBField
	func get_maxTargets() -> int:
		return __maxTargets.value
	func clear_maxTargets() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__maxTargets.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_maxTargets(value : int) -> void:
		__maxTargets.value = value

	var __targetMessage: PBField
	func get_targetMessage() -> String:
		return __targetMessage.value
	func clear_targetMessage() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__targetMessage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_targetMessage(value : String) -> void:
		__targetMessage.value = value

	var __targetingZone: PBField
	func get_targetingZone():
		return __targetingZone.value
	func clear_targetingZone() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__targetingZone.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_targetingZone(value) -> void:
		__targetingZone.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class TargetingAbility:
	func _init():
		var service

		__id = PBField.new("id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __id
		data[__id.tag] = service

		var __targets_default: Array[Targeting] = []
		__targets = PBField.new("targets", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 2, true, __targets_default)
		service = PBServiceField.new()
		service.field = __targets
		service.func_ref = Callable(self, "add_targets")
		data[__targets.tag] = service

		__text = PBField.new("text", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __text
		data[__text.tag] = service

	var data = {}

	var __id: PBField
	func get_id() -> String:
		return __id.value
	func clear_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_id(value : String) -> void:
		__id.value = value

	var __targets: PBField
	func get_targets() -> Array[Targeting]:
		return __targets.value
	func clear_targets() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__targets.value = []
	func add_targets() -> Targeting:
		var element = Targeting.new()
		__targets.value.append(element)
		return element

	var __text: PBField
	func get_text() -> String:
		return __text.value
	func clear_text() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__text.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_text(value : String) -> void:
		__text.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum FoilStyle {
	STANDARD = 0,
	BRUSHED_METAL = 1,
	PRISM_SHEEN = 2,
	ETCHED_GOLD = 3,
	VOID_FOIL = 4
}

enum CardFrameStyle {
	CARD_FRAME_STANDARD = 0,
	CARD_FRAME_TEXTLESS = 1
}

enum ParallaxStyle {
	PARALLAX_NONE = 0,
	PARALLAX_DEPTH = 1
}

class CardVariantPreferenceP:
	func _init():
		var service

		__cardId = PBField.new("cardId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __cardId
		data[__cardId.tag] = service

		__art_variant_id = PBField.new("art_variant_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __art_variant_id
		data[__art_variant_id.tag] = service

		__foil_style = PBField.new("foil_style", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __foil_style
		data[__foil_style.tag] = service

		__textless = PBField.new("textless", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __textless
		data[__textless.tag] = service

		__parallax_enabled = PBField.new("parallax_enabled", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __parallax_enabled
		data[__parallax_enabled.tag] = service

	var data = {}

	var __cardId: PBField
	func get_cardId() -> String:
		return __cardId.value
	func clear_cardId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__cardId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_cardId(value : String) -> void:
		__cardId.value = value

	var __art_variant_id: PBField
	func get_art_variant_id() -> String:
		return __art_variant_id.value
	func clear_art_variant_id() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__art_variant_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_art_variant_id(value : String) -> void:
		__art_variant_id.value = value

	var __foil_style: PBField
	func get_foil_style():
		return __foil_style.value
	func clear_foil_style() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__foil_style.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_foil_style(value) -> void:
		__foil_style.value = value

	var __textless: PBField
	func get_textless() -> bool:
		return __textless.value
	func clear_textless() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__textless.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_textless(value : bool) -> void:
		__textless.value = value

	var __parallax_enabled: PBField
	func get_parallax_enabled() -> bool:
		return __parallax_enabled.value
	func clear_parallax_enabled() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__parallax_enabled.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_parallax_enabled(value : bool) -> void:
		__parallax_enabled.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CardVariantCatalogEntryP:
	func _init():
		var service

		__cardId = PBField.new("cardId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __cardId
		data[__cardId.tag] = service

		__art_variant_id = PBField.new("art_variant_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __art_variant_id
		data[__art_variant_id.tag] = service

		__label = PBField.new("label", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __label
		data[__label.tag] = service

		__unlock_sku = PBField.new("unlock_sku", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __unlock_sku
		data[__unlock_sku.tag] = service

	var data = {}

	var __cardId: PBField
	func get_cardId() -> String:
		return __cardId.value
	func clear_cardId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__cardId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_cardId(value : String) -> void:
		__cardId.value = value

	var __art_variant_id: PBField
	func get_art_variant_id() -> String:
		return __art_variant_id.value
	func clear_art_variant_id() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__art_variant_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_art_variant_id(value : String) -> void:
		__art_variant_id.value = value

	var __label: PBField
	func get_label() -> String:
		return __label.value
	func clear_label() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__label.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_label(value : String) -> void:
		__label.value = value

	var __unlock_sku: PBField
	func get_unlock_sku() -> String:
		return __unlock_sku.value
	func clear_unlock_sku() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__unlock_sku.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_unlock_sku(value : String) -> void:
		__unlock_sku.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CardP:
	func _init():
		var service

		__id = PBField.new("id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __id
		data[__id.tag] = service

		__name = PBField.new("name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __name
		data[__name.tag] = service

		var __counters_default: Array[CounterGroup] = []
		__counters = PBField.new("counters", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 3, true, __counters_default)
		service = PBServiceField.new()
		service.field = __counters
		service.func_ref = Callable(self, "add_counters")
		data[__counters.tag] = service

		__depleted = PBField.new("depleted", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __depleted
		data[__depleted.tag] = service

		__marked = PBField.new("marked", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __marked
		data[__marked.tag] = service

		var __targets_default: Array[String] = []
		__targets = PBField.new("targets", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 6, true, __targets_default)
		service = PBServiceField.new()
		service.field = __targets
		data[__targets.tag] = service

		var __types_default: Array[String] = []
		__types = PBField.new("types", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 10, true, __types_default)
		service = PBServiceField.new()
		service.field = __types
		data[__types.tag] = service

		var __subtypes_default: Array[String] = []
		__subtypes = PBField.new("subtypes", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 12, true, __subtypes_default)
		service = PBServiceField.new()
		service.field = __subtypes
		data[__subtypes.tag] = service

		__set = PBField.new("set", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 17, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __set
		data[__set.tag] = service

		var __attachments_default: Array[String] = []
		__attachments = PBField.new("attachments", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 18, true, __attachments_default)
		service = PBServiceField.new()
		service.field = __attachments
		data[__attachments.tag] = service

		__description = PBField.new("description", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 19, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __description
		data[__description.tag] = service

		__Zone = PBField.new("Zone", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 24, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __Zone
		data[__Zone.tag] = service

		__controller = PBField.new("controller", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 25, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __controller
		data[__controller.tag] = service

		__playable = PBField.new("playable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 28, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __playable
		service.func_ref = Callable(self, "new_playable")
		data[__playable.tag] = service

		__studiable = PBField.new("studiable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 29, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __studiable
		service.func_ref = Callable(self, "new_studiable")
		data[__studiable.tag] = service

		__activatable = PBField.new("activatable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 30, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __activatable
		service.func_ref = Callable(self, "new_activatable")
		data[__activatable.tag] = service

		__damagable = PBField.new("damagable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 31, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __damagable
		service.func_ref = Callable(self, "new_damagable")
		data[__damagable.tag] = service

		__triggering = PBField.new("triggering", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 32, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __triggering
		service.func_ref = Callable(self, "new_triggering")
		data[__triggering.tag] = service

		__attachable = PBField.new("attachable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 33, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __attachable
		service.func_ref = Callable(self, "new_attachable")
		data[__attachable.tag] = service

		var __abilityKeywords_default: Array[String] = []
		__abilityKeywords = PBField.new("abilityKeywords", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 35, true, __abilityKeywords_default)
		service = PBServiceField.new()
		service.field = __abilityKeywords
		data[__abilityKeywords.tag] = service

		var __numberedKeywords_default: Array[KeywordP] = []
		__numberedKeywords = PBField.new("numberedKeywords", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 36, true, __numberedKeywords_default)
		service = PBServiceField.new()
		service.field = __numberedKeywords
		service.func_ref = Callable(self, "add_numberedKeywords")
		data[__numberedKeywords.tag] = service

		__transforming = PBField.new("transforming", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 37, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __transforming
		service.func_ref = Callable(self, "new_transforming")
		data[__transforming.tag] = service

		__flavor_text = PBField.new("flavor_text", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 38, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __flavor_text
		data[__flavor_text.tag] = service

		__art_variant_id = PBField.new("art_variant_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 39, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __art_variant_id
		data[__art_variant_id.tag] = service

		__foil_style = PBField.new("foil_style", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 40, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __foil_style
		data[__foil_style.tag] = service

		__textless = PBField.new("textless", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 41, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __textless
		data[__textless.tag] = service

		__parallax_enabled = PBField.new("parallax_enabled", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 42, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __parallax_enabled
		data[__parallax_enabled.tag] = service

	var data = {}

	var __id: PBField
	func get_id() -> String:
		return __id.value
	func clear_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_id(value : String) -> void:
		__id.value = value

	var __name: PBField
	func get_name() -> String:
		return __name.value
	func clear_name() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_name(value : String) -> void:
		__name.value = value

	var __counters: PBField
	func get_counters() -> Array[CounterGroup]:
		return __counters.value
	func clear_counters() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__counters.value = []
	func add_counters() -> CounterGroup:
		var element = CounterGroup.new()
		__counters.value.append(element)
		return element

	var __depleted: PBField
	func get_depleted() -> bool:
		return __depleted.value
	func clear_depleted() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__depleted.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_depleted(value : bool) -> void:
		__depleted.value = value

	var __marked: PBField
	func get_marked() -> bool:
		return __marked.value
	func clear_marked() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__marked.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_marked(value : bool) -> void:
		__marked.value = value

	var __targets: PBField
	func get_targets() -> Array[String]:
		return __targets.value
	func clear_targets() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__targets.value = []
	func add_targets(value : String) -> void:
		__targets.value.append(value)

	var __types: PBField
	func get_types() -> Array[String]:
		return __types.value
	func clear_types() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__types.value = []
	func add_types(value : String) -> void:
		__types.value.append(value)

	var __subtypes: PBField
	func get_subtypes() -> Array[String]:
		return __subtypes.value
	func clear_subtypes() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__subtypes.value = []
	func add_subtypes(value : String) -> void:
		__subtypes.value.append(value)

	var __set: PBField
	func get_set() -> String:
		return __set.value
	func clear_set() -> void:
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__set.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_set(value : String) -> void:
		__set.value = value

	var __attachments: PBField
	func get_attachments() -> Array[String]:
		return __attachments.value
	func clear_attachments() -> void:
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__attachments.value = []
	func add_attachments(value : String) -> void:
		__attachments.value.append(value)

	var __description: PBField
	func get_description() -> String:
		return __description.value
	func clear_description() -> void:
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__description.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_description(value : String) -> void:
		__description.value = value

	var __Zone: PBField
	func get_Zone() -> String:
		return __Zone.value
	func clear_Zone() -> void:
		data[24].state = PB_SERVICE_STATE.UNFILLED
		__Zone.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_Zone(value : String) -> void:
		__Zone.value = value

	var __controller: PBField
	func get_controller() -> String:
		return __controller.value
	func clear_controller() -> void:
		data[25].state = PB_SERVICE_STATE.UNFILLED
		__controller.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_controller(value : String) -> void:
		__controller.value = value

	var __playable: PBField
	func get_playable() -> PlayableP:
		return __playable.value
	func clear_playable() -> void:
		data[28].state = PB_SERVICE_STATE.UNFILLED
		__playable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_playable() -> PlayableP:
		__playable.value = PlayableP.new()
		return __playable.value

	var __studiable: PBField
	func get_studiable() -> StudiableP:
		return __studiable.value
	func clear_studiable() -> void:
		data[29].state = PB_SERVICE_STATE.UNFILLED
		__studiable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_studiable() -> StudiableP:
		__studiable.value = StudiableP.new()
		return __studiable.value

	var __activatable: PBField
	func get_activatable() -> ActivatableP:
		return __activatable.value
	func clear_activatable() -> void:
		data[30].state = PB_SERVICE_STATE.UNFILLED
		__activatable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_activatable() -> ActivatableP:
		__activatable.value = ActivatableP.new()
		return __activatable.value

	var __damagable: PBField
	func get_damagable() -> DamagableP:
		return __damagable.value
	func clear_damagable() -> void:
		data[31].state = PB_SERVICE_STATE.UNFILLED
		__damagable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_damagable() -> DamagableP:
		__damagable.value = DamagableP.new()
		return __damagable.value

	var __triggering: PBField
	func get_triggering() -> TriggeringP:
		return __triggering.value
	func clear_triggering() -> void:
		data[32].state = PB_SERVICE_STATE.UNFILLED
		__triggering.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_triggering() -> TriggeringP:
		__triggering.value = TriggeringP.new()
		return __triggering.value

	var __attachable: PBField
	func get_attachable() -> AttachableP:
		return __attachable.value
	func clear_attachable() -> void:
		data[33].state = PB_SERVICE_STATE.UNFILLED
		__attachable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_attachable() -> AttachableP:
		__attachable.value = AttachableP.new()
		return __attachable.value

	var __abilityKeywords: PBField
	func get_abilityKeywords() -> Array[String]:
		return __abilityKeywords.value
	func clear_abilityKeywords() -> void:
		data[35].state = PB_SERVICE_STATE.UNFILLED
		__abilityKeywords.value = []
	func add_abilityKeywords(value : String) -> void:
		__abilityKeywords.value.append(value)

	var __numberedKeywords: PBField
	func get_numberedKeywords() -> Array[KeywordP]:
		return __numberedKeywords.value
	func clear_numberedKeywords() -> void:
		data[36].state = PB_SERVICE_STATE.UNFILLED
		__numberedKeywords.value = []
	func add_numberedKeywords() -> KeywordP:
		var element = KeywordP.new()
		__numberedKeywords.value.append(element)
		return element

	var __transforming: PBField
	func get_transforming() -> TransformingP:
		return __transforming.value
	func clear_transforming() -> void:
		data[37].state = PB_SERVICE_STATE.UNFILLED
		__transforming.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_transforming() -> TransformingP:
		__transforming.value = TransformingP.new()
		return __transforming.value

	var __flavor_text: PBField
	func get_flavor_text() -> String:
		return __flavor_text.value
	func clear_flavor_text() -> void:
		data[38].state = PB_SERVICE_STATE.UNFILLED
		__flavor_text.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_flavor_text(value : String) -> void:
		__flavor_text.value = value

	var __art_variant_id: PBField
	func get_art_variant_id() -> String:
		return __art_variant_id.value
	func clear_art_variant_id() -> void:
		data[39].state = PB_SERVICE_STATE.UNFILLED
		__art_variant_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_art_variant_id(value : String) -> void:
		__art_variant_id.value = value

	var __foil_style: PBField
	func get_foil_style():
		return __foil_style.value
	func clear_foil_style() -> void:
		data[40].state = PB_SERVICE_STATE.UNFILLED
		__foil_style.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_foil_style(value) -> void:
		__foil_style.value = value

	var __textless: PBField
	func get_textless() -> bool:
		return __textless.value
	func clear_textless() -> void:
		data[41].state = PB_SERVICE_STATE.UNFILLED
		__textless.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_textless(value : bool) -> void:
		__textless.value = value

	var __parallax_enabled: PBField
	func get_parallax_enabled() -> bool:
		return __parallax_enabled.value
	func clear_parallax_enabled() -> void:
		data[42].state = PB_SERVICE_STATE.UNFILLED
		__parallax_enabled.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_parallax_enabled(value : bool) -> void:
		__parallax_enabled.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

	func get_cost():
		return __playable.value.get_cost() if __playable.value != null else ""

	func get_knowledgeCost():
		return __playable.value.get_knowledgeCost() if __playable.value != null else []

	func get_canPlay():
		return __playable.value.get_canPlay() if __playable.value != null else false

	func get_playTargets():
		return __playable.value.get_playTargets() if __playable.value != null else []

	func get_canStudy():
		return __studiable.value.get_canStudy() if __studiable.value != null else false

	func get_canActivate():
		return __activatable.value.get_canActivate() if __activatable.value != null else false

	func get_activateTargets():
		return __activatable.value.get_activateTargets() if __activatable.value != null else []

	func get_canAttack():
		return __damagable.value.get_canAttack() if __damagable.value != null else false

	func get_canBlock():
		return __damagable.value.get_canBlock() if __damagable.value != null else false

	func get_combat():
		return __damagable.value.get_combat() if __damagable.value != null else Combat.new()

class Player:
	func _init():
		var service

		__id = PBField.new("id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __id
		data[__id.tag] = service

		__username = PBField.new("username", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __username
		data[__username.tag] = service

		__deckSize = PBField.new("deckSize", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __deckSize
		data[__deckSize.tag] = service

		__energy = PBField.new("energy", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __energy
		data[__energy.tag] = service

		__maxEnergy = PBField.new("maxEnergy", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __maxEnergy
		data[__maxEnergy.tag] = service

		var __hand_default: Array[CardP] = []
		__hand = PBField.new("hand", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 6, true, __hand_default)
		service = PBServiceField.new()
		service.field = __hand
		service.func_ref = Callable(self, "add_hand")
		data[__hand.tag] = service

		var __play_default: Array[CardP] = []
		__play = PBField.new("play", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 7, true, __play_default)
		service = PBServiceField.new()
		service.field = __play
		service.func_ref = Callable(self, "add_play")
		data[__play.tag] = service

		var __discardPile_default: Array[CardP] = []
		__discardPile = PBField.new("discardPile", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 8, true, __discardPile_default)
		service = PBServiceField.new()
		service.field = __discardPile
		service.func_ref = Callable(self, "add_discardPile")
		data[__discardPile.tag] = service

		var __knowledgePool_default: Array[KnowledgeGroup] = []
		__knowledgePool = PBField.new("knowledgePool", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 9, true, __knowledgePool_default)
		service = PBServiceField.new()
		service.field = __knowledgePool
		service.func_ref = Callable(self, "add_knowledgePool")
		data[__knowledgePool.tag] = service

		__shield = PBField.new("shield", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __shield
		data[__shield.tag] = service

		__handSize = PBField.new("handSize", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __handSize
		data[__handSize.tag] = service

		__health = PBField.new("health", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __health
		data[__health.tag] = service

		__time = PBField.new("time", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __time
		data[__time.tag] = service

		var __deckColors_default: Array[KnowledgeGroup] = []
		__deckColors = PBField.new("deckColors", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 14, true, __deckColors_default)
		service = PBServiceField.new()
		service.field = __deckColors
		service.func_ref = Callable(self, "add_deckColors")
		data[__deckColors.tag] = service

		__freePlayCredits = PBField.new("freePlayCredits", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 15, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __freePlayCredits
		data[__freePlayCredits.tag] = service

		__studiesLeft = PBField.new("studiesLeft", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 16, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __studiesLeft
		data[__studiesLeft.tag] = service

		__debt = PBField.new("debt", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 17, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __debt
		data[__debt.tag] = service

	var data = {}

	var __id: PBField
	func get_id() -> String:
		return __id.value
	func clear_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_id(value : String) -> void:
		__id.value = value

	var __username: PBField
	func get_username() -> String:
		return __username.value
	func clear_username() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__username.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_username(value : String) -> void:
		__username.value = value

	var __deckSize: PBField
	func get_deckSize() -> int:
		return __deckSize.value
	func clear_deckSize() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__deckSize.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_deckSize(value : int) -> void:
		__deckSize.value = value

	var __energy: PBField
	func get_energy() -> int:
		return __energy.value
	func clear_energy() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__energy.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_energy(value : int) -> void:
		__energy.value = value

	var __maxEnergy: PBField
	func get_maxEnergy() -> int:
		return __maxEnergy.value
	func clear_maxEnergy() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__maxEnergy.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_maxEnergy(value : int) -> void:
		__maxEnergy.value = value

	var __hand: PBField
	func get_hand() -> Array[CardP]:
		return __hand.value
	func clear_hand() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__hand.value = []
	func add_hand() -> CardP:
		var element = CardP.new()
		__hand.value.append(element)
		return element

	var __play: PBField
	func get_play() -> Array[CardP]:
		return __play.value
	func clear_play() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__play.value = []
	func add_play() -> CardP:
		var element = CardP.new()
		__play.value.append(element)
		return element

	var __discardPile: PBField
	func get_discardPile() -> Array[CardP]:
		return __discardPile.value
	func clear_discardPile() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__discardPile.value = []
	func add_discardPile() -> CardP:
		var element = CardP.new()
		__discardPile.value.append(element)
		return element

	var __knowledgePool: PBField
	func get_knowledgePool() -> Array[KnowledgeGroup]:
		return __knowledgePool.value
	func clear_knowledgePool() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__knowledgePool.value = []
	func add_knowledgePool() -> KnowledgeGroup:
		var element = KnowledgeGroup.new()
		__knowledgePool.value.append(element)
		return element

	var __shield: PBField
	func get_shield() -> int:
		return __shield.value
	func clear_shield() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__shield.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_shield(value : int) -> void:
		__shield.value = value

	var __handSize: PBField
	func get_handSize() -> int:
		return __handSize.value
	func clear_handSize() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__handSize.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_handSize(value : int) -> void:
		__handSize.value = value

	var __health: PBField
	func get_health() -> int:
		return __health.value
	func clear_health() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__health.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_health(value : int) -> void:
		__health.value = value

	var __time: PBField
	func get_time() -> int:
		return __time.value
	func clear_time() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__time.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_time(value : int) -> void:
		__time.value = value

	var __deckColors: PBField
	func get_deckColors() -> Array[KnowledgeGroup]:
		return __deckColors.value
	func clear_deckColors() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__deckColors.value = []
	func add_deckColors() -> KnowledgeGroup:
		var element = KnowledgeGroup.new()
		__deckColors.value.append(element)
		return element

	var __freePlayCredits: PBField
	func get_freePlayCredits() -> int:
		return __freePlayCredits.value
	func clear_freePlayCredits() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__freePlayCredits.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_freePlayCredits(value : int) -> void:
		__freePlayCredits.value = value

	var __studiesLeft: PBField
	func get_studiesLeft() -> int:
		return __studiesLeft.value
	func clear_studiesLeft() -> void:
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__studiesLeft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_studiesLeft(value : int) -> void:
		__studiesLeft.value = value

	var __debt: PBField
	func get_debt() -> int:
		return __debt.value
	func clear_debt() -> void:
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__debt.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_debt(value : int) -> void:
		__debt.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class GameStateP:
	func _init():
		var service

		__id = PBField.new("id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __id
		data[__id.tag] = service

		__phase = PBField.new("phase", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __phase
		data[__phase.tag] = service

		__turnPlayer = PBField.new("turnPlayer", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __turnPlayer
		data[__turnPlayer.tag] = service

		__activePlayer = PBField.new("activePlayer", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __activePlayer
		data[__activePlayer.tag] = service

		var __attackers_default: Array[String] = []
		__attackers = PBField.new("attackers", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 5, true, __attackers_default)
		service = PBServiceField.new()
		service.field = __attackers
		data[__attackers.tag] = service

		var __blockers_default: Array[String] = []
		__blockers = PBField.new("blockers", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 6, true, __blockers_default)
		service = PBServiceField.new()
		service.field = __blockers
		data[__blockers.tag] = service

		var __stack_default: Array[CardP] = []
		__stack = PBField.new("stack", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 7, true, __stack_default)
		service = PBServiceField.new()
		service.field = __stack
		service.func_ref = Callable(self, "add_stack")
		data[__stack.tag] = service

		__player = PBField.new("player", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __player
		service.func_ref = Callable(self, "new_player")
		data[__player.tag] = service

		__opponent = PBField.new("opponent", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __opponent
		service.func_ref = Callable(self, "new_opponent")
		data[__opponent.tag] = service

		__revision = PBField.new("revision", PB_DATA_TYPE.UINT64, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.UINT64])
		service = PBServiceField.new()
		service.field = __revision
		data[__revision.tag] = service

	var data = {}

	var __id: PBField
	func get_id() -> String:
		return __id.value
	func clear_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_id(value : String) -> void:
		__id.value = value

	var __phase: PBField
	func get_phase():
		return __phase.value
	func clear_phase() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__phase.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_phase(value) -> void:
		__phase.value = value

	var __turnPlayer: PBField
	func get_turnPlayer() -> String:
		return __turnPlayer.value
	func clear_turnPlayer() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__turnPlayer.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_turnPlayer(value : String) -> void:
		__turnPlayer.value = value

	var __activePlayer: PBField
	func get_activePlayer() -> String:
		return __activePlayer.value
	func clear_activePlayer() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__activePlayer.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_activePlayer(value : String) -> void:
		__activePlayer.value = value

	var __attackers: PBField
	func get_attackers() -> Array[String]:
		return __attackers.value
	func clear_attackers() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__attackers.value = []
	func add_attackers(value : String) -> void:
		__attackers.value.append(value)

	var __blockers: PBField
	func get_blockers() -> Array[String]:
		return __blockers.value
	func clear_blockers() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__blockers.value = []
	func add_blockers(value : String) -> void:
		__blockers.value.append(value)

	var __stack: PBField
	func get_stack() -> Array[CardP]:
		return __stack.value
	func clear_stack() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__stack.value = []
	func add_stack() -> CardP:
		var element = CardP.new()
		__stack.value.append(element)
		return element

	var __player: PBField
	func get_player() -> Player:
		return __player.value
	func clear_player() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_player() -> Player:
		__player.value = Player.new()
		return __player.value

	var __opponent: PBField
	func get_opponent() -> Player:
		return __opponent.value
	func clear_opponent() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__opponent.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_opponent() -> Player:
		__opponent.value = Player.new()
		return __opponent.value

	var __revision: PBField
	func get_revision() -> int:
		return __revision.value
	func clear_revision() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__revision.value = DEFAULT_VALUES_3[PB_DATA_TYPE.UINT64]
	func set_revision(value : int) -> void:
		__revision.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum DeltaSide {
	DELTA_SIDE_UNSPECIFIED = 0,
	DELTA_SIDE_SELF = 1,
	DELTA_SIDE_OPPONENT = 2
}

enum DeltaZone {
	DELTA_ZONE_UNSPECIFIED = 0,
	DELTA_ZONE_HAND = 1,
	DELTA_ZONE_PLAY = 2,
	DELTA_ZONE_DISCARD_PILE = 3,
	DELTA_ZONE_STACK = 4
}

class Int32ValueP:
	func _init():
		var service

		__value = PBField.new("value", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __value
		data[__value.tag] = service

	var data = {}

	var __value: PBField
	func get_value() -> int:
		return __value.value
	func clear_value() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__value.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_value(value : int) -> void:
		__value.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class BoolValueP:
	func _init():
		var service

		__value = PBField.new("value", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __value
		data[__value.tag] = service

	var data = {}

	var __value: PBField
	func get_value() -> bool:
		return __value.value
	func clear_value() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__value.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_value(value : bool) -> void:
		__value.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class StringValueP:
	func _init():
		var service

		__value = PBField.new("value", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __value
		data[__value.tag] = service

	var data = {}

	var __value: PBField
	func get_value() -> String:
		return __value.value
	func clear_value() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__value.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_value(value : String) -> void:
		__value.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class StringListP:
	func _init():
		var service

		var __values_default: Array[String] = []
		__values = PBField.new("values", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 1, true, __values_default)
		service = PBServiceField.new()
		service.field = __values
		data[__values.tag] = service

	var data = {}

	var __values: PBField
	func get_values() -> Array[String]:
		return __values.value
	func clear_values() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__values.value = []
	func add_values(value : String) -> void:
		__values.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CounterListP:
	func _init():
		var service

		var __values_default: Array[CounterGroup] = []
		__values = PBField.new("values", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __values_default)
		service = PBServiceField.new()
		service.field = __values
		service.func_ref = Callable(self, "add_values")
		data[__values.tag] = service

	var data = {}

	var __values: PBField
	func get_values() -> Array[CounterGroup]:
		return __values.value
	func clear_values() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__values.value = []
	func add_values() -> CounterGroup:
		var element = CounterGroup.new()
		__values.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class KeywordListP:
	func _init():
		var service

		var __values_default: Array[KeywordP] = []
		__values = PBField.new("values", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __values_default)
		service = PBServiceField.new()
		service.field = __values
		service.func_ref = Callable(self, "add_values")
		data[__values.tag] = service

	var data = {}

	var __values: PBField
	func get_values() -> Array[KeywordP]:
		return __values.value
	func clear_values() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__values.value = []
	func add_values() -> KeywordP:
		var element = KeywordP.new()
		__values.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class KnowledgeListP:
	func _init():
		var service

		var __entries_default: Array[KnowledgeGroup] = []
		__entries = PBField.new("entries", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 1, true, __entries_default)
		service = PBServiceField.new()
		service.field = __entries
		service.func_ref = Callable(self, "add_entries")
		data[__entries.tag] = service

	var data = {}

	var __entries: PBField
	func get_entries() -> Array[KnowledgeGroup]:
		return __entries.value
	func clear_entries() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__entries.value = []
	func add_entries() -> KnowledgeGroup:
		var element = KnowledgeGroup.new()
		__entries.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class MatchHeaderDelta:
	func _init():
		var service

		__phase = PBField.new("phase", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __phase
		data[__phase.tag] = service

		__turnPlayer = PBField.new("turnPlayer", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __turnPlayer
		data[__turnPlayer.tag] = service

		__activePlayer = PBField.new("activePlayer", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __activePlayer
		data[__activePlayer.tag] = service

	var data = {}

	var __phase: PBField
	func get_phase():
		return __phase.value
	func clear_phase() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__phase.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_phase(value) -> void:
		__phase.value = value

	var __turnPlayer: PBField
	func get_turnPlayer() -> String:
		return __turnPlayer.value
	func clear_turnPlayer() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__turnPlayer.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_turnPlayer(value : String) -> void:
		__turnPlayer.value = value

	var __activePlayer: PBField
	func get_activePlayer() -> String:
		return __activePlayer.value
	func clear_activePlayer() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__activePlayer.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_activePlayer(value : String) -> void:
		__activePlayer.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CombatRosterDelta:
	func _init():
		var service

		var __attackers_default: Array[String] = []
		__attackers = PBField.new("attackers", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 1, true, __attackers_default)
		service = PBServiceField.new()
		service.field = __attackers
		data[__attackers.tag] = service

		var __blockers_default: Array[String] = []
		__blockers = PBField.new("blockers", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 2, true, __blockers_default)
		service = PBServiceField.new()
		service.field = __blockers
		data[__blockers.tag] = service

	var data = {}

	var __attackers: PBField
	func get_attackers() -> Array[String]:
		return __attackers.value
	func clear_attackers() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__attackers.value = []
	func add_attackers(value : String) -> void:
		__attackers.value.append(value)

	var __blockers: PBField
	func get_blockers() -> Array[String]:
		return __blockers.value
	func clear_blockers() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__blockers.value = []
	func add_blockers(value : String) -> void:
		__blockers.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class PlayerDelta:
	func _init():
		var service

		__side = PBField.new("side", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __side
		data[__side.tag] = service

		__deckSize = PBField.new("deckSize", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __deckSize
		service.func_ref = Callable(self, "new_deckSize")
		data[__deckSize.tag] = service

		__energy = PBField.new("energy", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __energy
		service.func_ref = Callable(self, "new_energy")
		data[__energy.tag] = service

		__maxEnergy = PBField.new("maxEnergy", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __maxEnergy
		service.func_ref = Callable(self, "new_maxEnergy")
		data[__maxEnergy.tag] = service

		__shield = PBField.new("shield", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __shield
		service.func_ref = Callable(self, "new_shield")
		data[__shield.tag] = service

		__handSize = PBField.new("handSize", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __handSize
		service.func_ref = Callable(self, "new_handSize")
		data[__handSize.tag] = service

		__health = PBField.new("health", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __health
		service.func_ref = Callable(self, "new_health")
		data[__health.tag] = service

		__time = PBField.new("time", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __time
		service.func_ref = Callable(self, "new_time")
		data[__time.tag] = service

		__freePlayCredits = PBField.new("freePlayCredits", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __freePlayCredits
		service.func_ref = Callable(self, "new_freePlayCredits")
		data[__freePlayCredits.tag] = service

		__studiesLeft = PBField.new("studiesLeft", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __studiesLeft
		service.func_ref = Callable(self, "new_studiesLeft")
		data[__studiesLeft.tag] = service

		__debt = PBField.new("debt", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __debt
		service.func_ref = Callable(self, "new_debt")
		data[__debt.tag] = service

		__knowledgePool = PBField.new("knowledgePool", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __knowledgePool
		service.func_ref = Callable(self, "new_knowledgePool")
		data[__knowledgePool.tag] = service

		__deckColors = PBField.new("deckColors", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __deckColors
		service.func_ref = Callable(self, "new_deckColors")
		data[__deckColors.tag] = service

	var data = {}

	var __side: PBField
	func get_side():
		return __side.value
	func clear_side() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__side.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_side(value) -> void:
		__side.value = value

	var __deckSize: PBField
	func get_deckSize() -> Int32ValueP:
		return __deckSize.value
	func clear_deckSize() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__deckSize.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_deckSize() -> Int32ValueP:
		__deckSize.value = Int32ValueP.new()
		return __deckSize.value

	var __energy: PBField
	func get_energy() -> Int32ValueP:
		return __energy.value
	func clear_energy() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__energy.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_energy() -> Int32ValueP:
		__energy.value = Int32ValueP.new()
		return __energy.value

	var __maxEnergy: PBField
	func get_maxEnergy() -> Int32ValueP:
		return __maxEnergy.value
	func clear_maxEnergy() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__maxEnergy.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_maxEnergy() -> Int32ValueP:
		__maxEnergy.value = Int32ValueP.new()
		return __maxEnergy.value

	var __shield: PBField
	func get_shield() -> Int32ValueP:
		return __shield.value
	func clear_shield() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__shield.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_shield() -> Int32ValueP:
		__shield.value = Int32ValueP.new()
		return __shield.value

	var __handSize: PBField
	func get_handSize() -> Int32ValueP:
		return __handSize.value
	func clear_handSize() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__handSize.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_handSize() -> Int32ValueP:
		__handSize.value = Int32ValueP.new()
		return __handSize.value

	var __health: PBField
	func get_health() -> Int32ValueP:
		return __health.value
	func clear_health() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__health.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_health() -> Int32ValueP:
		__health.value = Int32ValueP.new()
		return __health.value

	var __time: PBField
	func get_time() -> Int32ValueP:
		return __time.value
	func clear_time() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__time.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_time() -> Int32ValueP:
		__time.value = Int32ValueP.new()
		return __time.value

	var __freePlayCredits: PBField
	func get_freePlayCredits() -> Int32ValueP:
		return __freePlayCredits.value
	func clear_freePlayCredits() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__freePlayCredits.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_freePlayCredits() -> Int32ValueP:
		__freePlayCredits.value = Int32ValueP.new()
		return __freePlayCredits.value

	var __studiesLeft: PBField
	func get_studiesLeft() -> Int32ValueP:
		return __studiesLeft.value
	func clear_studiesLeft() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__studiesLeft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_studiesLeft() -> Int32ValueP:
		__studiesLeft.value = Int32ValueP.new()
		return __studiesLeft.value

	var __debt: PBField
	func get_debt() -> Int32ValueP:
		return __debt.value
	func clear_debt() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__debt.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_debt() -> Int32ValueP:
		__debt.value = Int32ValueP.new()
		return __debt.value

	var __knowledgePool: PBField
	func get_knowledgePool() -> KnowledgeListP:
		return __knowledgePool.value
	func clear_knowledgePool() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__knowledgePool.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_knowledgePool() -> KnowledgeListP:
		__knowledgePool.value = KnowledgeListP.new()
		return __knowledgePool.value

	var __deckColors: PBField
	func get_deckColors() -> KnowledgeListP:
		return __deckColors.value
	func clear_deckColors() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__deckColors.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_deckColors() -> KnowledgeListP:
		__deckColors.value = KnowledgeListP.new()
		return __deckColors.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CardPatchOp:
	func _init():
		var service

		__cardId = PBField.new("cardId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __cardId
		data[__cardId.tag] = service

		__side = PBField.new("side", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __side
		data[__side.tag] = service

		__zone = PBField.new("zone", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __zone
		data[__zone.tag] = service

		__depleted = PBField.new("depleted", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __depleted
		service.func_ref = Callable(self, "new_depleted")
		data[__depleted.tag] = service

		__marked = PBField.new("marked", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __marked
		service.func_ref = Callable(self, "new_marked")
		data[__marked.tag] = service

		__zoneName = PBField.new("zoneName", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __zoneName
		service.func_ref = Callable(self, "new_zoneName")
		data[__zoneName.tag] = service

		__controller = PBField.new("controller", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __controller
		service.func_ref = Callable(self, "new_controller")
		data[__controller.tag] = service

		__counters = PBField.new("counters", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __counters
		service.func_ref = Callable(self, "new_counters")
		data[__counters.tag] = service

		__targets = PBField.new("targets", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __targets
		service.func_ref = Callable(self, "new_targets")
		data[__targets.tag] = service

		__attachments = PBField.new("attachments", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __attachments
		service.func_ref = Callable(self, "new_attachments")
		data[__attachments.tag] = service

		__abilityKeywords = PBField.new("abilityKeywords", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __abilityKeywords
		service.func_ref = Callable(self, "new_abilityKeywords")
		data[__abilityKeywords.tag] = service

		__numberedKeywords = PBField.new("numberedKeywords", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __numberedKeywords
		service.func_ref = Callable(self, "new_numberedKeywords")
		data[__numberedKeywords.tag] = service

		__playable = PBField.new("playable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __playable
		service.func_ref = Callable(self, "new_playable")
		data[__playable.tag] = service

		__clearPlayable = PBField.new("clearPlayable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 14, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __clearPlayable
		service.func_ref = Callable(self, "new_clearPlayable")
		data[__clearPlayable.tag] = service

		__studiable = PBField.new("studiable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 15, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __studiable
		service.func_ref = Callable(self, "new_studiable")
		data[__studiable.tag] = service

		__clearStudiable = PBField.new("clearStudiable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 16, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __clearStudiable
		service.func_ref = Callable(self, "new_clearStudiable")
		data[__clearStudiable.tag] = service

		__activatable = PBField.new("activatable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 17, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __activatable
		service.func_ref = Callable(self, "new_activatable")
		data[__activatable.tag] = service

		__clearActivatable = PBField.new("clearActivatable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 18, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __clearActivatable
		service.func_ref = Callable(self, "new_clearActivatable")
		data[__clearActivatable.tag] = service

		__damagable = PBField.new("damagable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 19, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __damagable
		service.func_ref = Callable(self, "new_damagable")
		data[__damagable.tag] = service

		__clearDamagable = PBField.new("clearDamagable", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 20, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __clearDamagable
		service.func_ref = Callable(self, "new_clearDamagable")
		data[__clearDamagable.tag] = service

		__transforming = PBField.new("transforming", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 21, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __transforming
		service.func_ref = Callable(self, "new_transforming")
		data[__transforming.tag] = service

		__clearTransforming = PBField.new("clearTransforming", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 22, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __clearTransforming
		service.func_ref = Callable(self, "new_clearTransforming")
		data[__clearTransforming.tag] = service

	var data = {}

	var __cardId: PBField
	func get_cardId() -> String:
		return __cardId.value
	func clear_cardId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__cardId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_cardId(value : String) -> void:
		__cardId.value = value

	var __side: PBField
	func get_side():
		return __side.value
	func clear_side() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__side.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_side(value) -> void:
		__side.value = value

	var __zone: PBField
	func get_zone():
		return __zone.value
	func clear_zone() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__zone.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_zone(value) -> void:
		__zone.value = value

	var __depleted: PBField
	func get_depleted() -> BoolValueP:
		return __depleted.value
	func clear_depleted() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__depleted.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_depleted() -> BoolValueP:
		__depleted.value = BoolValueP.new()
		return __depleted.value

	var __marked: PBField
	func get_marked() -> BoolValueP:
		return __marked.value
	func clear_marked() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__marked.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_marked() -> BoolValueP:
		__marked.value = BoolValueP.new()
		return __marked.value

	var __zoneName: PBField
	func get_zoneName() -> StringValueP:
		return __zoneName.value
	func clear_zoneName() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__zoneName.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_zoneName() -> StringValueP:
		__zoneName.value = StringValueP.new()
		return __zoneName.value

	var __controller: PBField
	func get_controller() -> StringValueP:
		return __controller.value
	func clear_controller() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__controller.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_controller() -> StringValueP:
		__controller.value = StringValueP.new()
		return __controller.value

	var __counters: PBField
	func get_counters() -> CounterListP:
		return __counters.value
	func clear_counters() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__counters.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_counters() -> CounterListP:
		__counters.value = CounterListP.new()
		return __counters.value

	var __targets: PBField
	func get_targets() -> StringListP:
		return __targets.value
	func clear_targets() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__targets.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_targets() -> StringListP:
		__targets.value = StringListP.new()
		return __targets.value

	var __attachments: PBField
	func get_attachments() -> StringListP:
		return __attachments.value
	func clear_attachments() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__attachments.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_attachments() -> StringListP:
		__attachments.value = StringListP.new()
		return __attachments.value

	var __abilityKeywords: PBField
	func get_abilityKeywords() -> StringListP:
		return __abilityKeywords.value
	func clear_abilityKeywords() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__abilityKeywords.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_abilityKeywords() -> StringListP:
		__abilityKeywords.value = StringListP.new()
		return __abilityKeywords.value

	var __numberedKeywords: PBField
	func get_numberedKeywords() -> KeywordListP:
		return __numberedKeywords.value
	func clear_numberedKeywords() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__numberedKeywords.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_numberedKeywords() -> KeywordListP:
		__numberedKeywords.value = KeywordListP.new()
		return __numberedKeywords.value

	var __playable: PBField
	func get_playable() -> PlayableP:
		return __playable.value
	func clear_playable() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__playable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_playable() -> PlayableP:
		__playable.value = PlayableP.new()
		return __playable.value

	var __clearPlayable: PBField
	func get_clearPlayable() -> BoolValueP:
		return __clearPlayable.value
	func clear_clearPlayable() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__clearPlayable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_clearPlayable() -> BoolValueP:
		__clearPlayable.value = BoolValueP.new()
		return __clearPlayable.value

	var __studiable: PBField
	func get_studiable() -> StudiableP:
		return __studiable.value
	func clear_studiable() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__studiable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_studiable() -> StudiableP:
		__studiable.value = StudiableP.new()
		return __studiable.value

	var __clearStudiable: PBField
	func get_clearStudiable() -> BoolValueP:
		return __clearStudiable.value
	func clear_clearStudiable() -> void:
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__clearStudiable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_clearStudiable() -> BoolValueP:
		__clearStudiable.value = BoolValueP.new()
		return __clearStudiable.value

	var __activatable: PBField
	func get_activatable() -> ActivatableP:
		return __activatable.value
	func clear_activatable() -> void:
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__activatable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_activatable() -> ActivatableP:
		__activatable.value = ActivatableP.new()
		return __activatable.value

	var __clearActivatable: PBField
	func get_clearActivatable() -> BoolValueP:
		return __clearActivatable.value
	func clear_clearActivatable() -> void:
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__clearActivatable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_clearActivatable() -> BoolValueP:
		__clearActivatable.value = BoolValueP.new()
		return __clearActivatable.value

	var __damagable: PBField
	func get_damagable() -> DamagableP:
		return __damagable.value
	func clear_damagable() -> void:
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__damagable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_damagable() -> DamagableP:
		__damagable.value = DamagableP.new()
		return __damagable.value

	var __clearDamagable: PBField
	func get_clearDamagable() -> BoolValueP:
		return __clearDamagable.value
	func clear_clearDamagable() -> void:
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__clearDamagable.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_clearDamagable() -> BoolValueP:
		__clearDamagable.value = BoolValueP.new()
		return __clearDamagable.value

	var __transforming: PBField
	func get_transforming() -> TransformingP:
		return __transforming.value
	func clear_transforming() -> void:
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__transforming.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_transforming() -> TransformingP:
		__transforming.value = TransformingP.new()
		return __transforming.value

	var __clearTransforming: PBField
	func get_clearTransforming() -> BoolValueP:
		return __clearTransforming.value
	func clear_clearTransforming() -> void:
		data[22].state = PB_SERVICE_STATE.UNFILLED
		__clearTransforming.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_clearTransforming() -> BoolValueP:
		__clearTransforming.value = BoolValueP.new()
		return __clearTransforming.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CardUpsertOp:
	func _init():
		var service

		__side = PBField.new("side", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __side
		data[__side.tag] = service

		__zone = PBField.new("zone", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __zone
		data[__zone.tag] = service

		__index = PBField.new("index", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __index
		data[__index.tag] = service

		__card = PBField.new("card", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __card
		service.func_ref = Callable(self, "new_card")
		data[__card.tag] = service

	var data = {}

	var __side: PBField
	func get_side():
		return __side.value
	func clear_side() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__side.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_side(value) -> void:
		__side.value = value

	var __zone: PBField
	func get_zone():
		return __zone.value
	func clear_zone() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__zone.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_zone(value) -> void:
		__zone.value = value

	var __index: PBField
	func get_index() -> int:
		return __index.value
	func clear_index() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__index.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_index(value : int) -> void:
		__index.value = value

	var __card: PBField
	func get_card() -> CardP:
		return __card.value
	func clear_card() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__card.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_card() -> CardP:
		__card.value = CardP.new()
		return __card.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CardMoveOp:
	func _init():
		var service

		__cardId = PBField.new("cardId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __cardId
		data[__cardId.tag] = service

		__fromSide = PBField.new("fromSide", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __fromSide
		data[__fromSide.tag] = service

		__fromZone = PBField.new("fromZone", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __fromZone
		data[__fromZone.tag] = service

		__toSide = PBField.new("toSide", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __toSide
		data[__toSide.tag] = service

		__toZone = PBField.new("toZone", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __toZone
		data[__toZone.tag] = service

		__toIndex = PBField.new("toIndex", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __toIndex
		data[__toIndex.tag] = service

		__patch = PBField.new("patch", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __patch
		service.func_ref = Callable(self, "new_patch")
		data[__patch.tag] = service

	var data = {}

	var __cardId: PBField
	func get_cardId() -> String:
		return __cardId.value
	func clear_cardId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__cardId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_cardId(value : String) -> void:
		__cardId.value = value

	var __fromSide: PBField
	func get_fromSide():
		return __fromSide.value
	func clear_fromSide() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__fromSide.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_fromSide(value) -> void:
		__fromSide.value = value

	var __fromZone: PBField
	func get_fromZone():
		return __fromZone.value
	func clear_fromZone() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__fromZone.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_fromZone(value) -> void:
		__fromZone.value = value

	var __toSide: PBField
	func get_toSide():
		return __toSide.value
	func clear_toSide() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__toSide.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_toSide(value) -> void:
		__toSide.value = value

	var __toZone: PBField
	func get_toZone():
		return __toZone.value
	func clear_toZone() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__toZone.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_toZone(value) -> void:
		__toZone.value = value

	var __toIndex: PBField
	func get_toIndex() -> int:
		return __toIndex.value
	func clear_toIndex() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__toIndex.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_toIndex(value : int) -> void:
		__toIndex.value = value

	var __patch: PBField
	func get_patch() -> CardPatchOp:
		return __patch.value
	func clear_patch() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__patch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_patch() -> CardPatchOp:
		__patch.value = CardPatchOp.new()
		return __patch.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class CardRemoveOp:
	func _init():
		var service

		__side = PBField.new("side", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __side
		data[__side.tag] = service

		__zone = PBField.new("zone", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __zone
		data[__zone.tag] = service

		__cardId = PBField.new("cardId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __cardId
		data[__cardId.tag] = service

	var data = {}

	var __side: PBField
	func get_side():
		return __side.value
	func clear_side() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__side.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_side(value) -> void:
		__side.value = value

	var __zone: PBField
	func get_zone():
		return __zone.value
	func clear_zone() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__zone.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_zone(value) -> void:
		__zone.value = value

	var __cardId: PBField
	func get_cardId() -> String:
		return __cardId.value
	func clear_cardId() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__cardId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_cardId(value : String) -> void:
		__cardId.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class ZoneReorderOp:
	func _init():
		var service

		__side = PBField.new("side", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __side
		data[__side.tag] = service

		__zone = PBField.new("zone", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __zone
		data[__zone.tag] = service

		var __cardIds_default: Array[String] = []
		__cardIds = PBField.new("cardIds", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 3, true, __cardIds_default)
		service = PBServiceField.new()
		service.field = __cardIds
		data[__cardIds.tag] = service

	var data = {}

	var __side: PBField
	func get_side():
		return __side.value
	func clear_side() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__side.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_side(value) -> void:
		__side.value = value

	var __zone: PBField
	func get_zone():
		return __zone.value
	func clear_zone() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__zone.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_zone(value) -> void:
		__zone.value = value

	var __cardIds: PBField
	func get_cardIds() -> Array[String]:
		return __cardIds.value
	func clear_cardIds() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__cardIds.value = []
	func add_cardIds(value : String) -> void:
		__cardIds.value.append(value)

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class StateDeltaOp:
	func _init():
		var service

		__header = PBField.new("header", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __header
		service.func_ref = Callable(self, "new_header")
		data[__header.tag] = service

		__combatRoster = PBField.new("combatRoster", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __combatRoster
		service.func_ref = Callable(self, "new_combatRoster")
		data[__combatRoster.tag] = service

		__player = PBField.new("player", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __player
		service.func_ref = Callable(self, "new_player")
		data[__player.tag] = service

		__cardUpsert = PBField.new("cardUpsert", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __cardUpsert
		service.func_ref = Callable(self, "new_cardUpsert")
		data[__cardUpsert.tag] = service

		__cardMove = PBField.new("cardMove", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __cardMove
		service.func_ref = Callable(self, "new_cardMove")
		data[__cardMove.tag] = service

		__cardRemove = PBField.new("cardRemove", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __cardRemove
		service.func_ref = Callable(self, "new_cardRemove")
		data[__cardRemove.tag] = service

		__cardPatch = PBField.new("cardPatch", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __cardPatch
		service.func_ref = Callable(self, "new_cardPatch")
		data[__cardPatch.tag] = service

		__zoneReorder = PBField.new("zoneReorder", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __zoneReorder
		service.func_ref = Callable(self, "new_zoneReorder")
		data[__zoneReorder.tag] = service

	var data = {}

	var __header: PBField
	func has_header() -> bool:
		return data[1].state == PB_SERVICE_STATE.FILLED
	func get_header() -> MatchHeaderDelta:
		return __header.value
	func clear_header() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__header.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_header() -> MatchHeaderDelta:
		data[1].state = PB_SERVICE_STATE.FILLED
		__combatRoster.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__cardUpsert.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__cardMove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__cardRemove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardPatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__zoneReorder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__header.value = MatchHeaderDelta.new()
		return __header.value

	var __combatRoster: PBField
	func has_combatRoster() -> bool:
		return data[2].state == PB_SERVICE_STATE.FILLED
	func get_combatRoster() -> CombatRosterDelta:
		return __combatRoster.value
	func clear_combatRoster() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__combatRoster.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_combatRoster() -> CombatRosterDelta:
		__header.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		data[2].state = PB_SERVICE_STATE.FILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__cardUpsert.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__cardMove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__cardRemove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardPatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__zoneReorder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__combatRoster.value = CombatRosterDelta.new()
		return __combatRoster.value

	var __player: PBField
	func has_player() -> bool:
		return data[3].state == PB_SERVICE_STATE.FILLED
	func get_player() -> PlayerDelta:
		return __player.value
	func clear_player() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_player() -> PlayerDelta:
		__header.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__combatRoster.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		data[3].state = PB_SERVICE_STATE.FILLED
		__cardUpsert.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__cardMove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__cardRemove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardPatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__zoneReorder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__player.value = PlayerDelta.new()
		return __player.value

	var __cardUpsert: PBField
	func has_cardUpsert() -> bool:
		return data[4].state == PB_SERVICE_STATE.FILLED
	func get_cardUpsert() -> CardUpsertOp:
		return __cardUpsert.value
	func clear_cardUpsert() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__cardUpsert.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_cardUpsert() -> CardUpsertOp:
		__header.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__combatRoster.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		data[4].state = PB_SERVICE_STATE.FILLED
		__cardMove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__cardRemove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardPatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__zoneReorder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__cardUpsert.value = CardUpsertOp.new()
		return __cardUpsert.value

	var __cardMove: PBField
	func has_cardMove() -> bool:
		return data[5].state == PB_SERVICE_STATE.FILLED
	func get_cardMove() -> CardMoveOp:
		return __cardMove.value
	func clear_cardMove() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__cardMove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_cardMove() -> CardMoveOp:
		__header.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__combatRoster.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__cardUpsert.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		data[5].state = PB_SERVICE_STATE.FILLED
		__cardRemove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardPatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__zoneReorder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__cardMove.value = CardMoveOp.new()
		return __cardMove.value

	var __cardRemove: PBField
	func has_cardRemove() -> bool:
		return data[6].state == PB_SERVICE_STATE.FILLED
	func get_cardRemove() -> CardRemoveOp:
		return __cardRemove.value
	func clear_cardRemove() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardRemove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_cardRemove() -> CardRemoveOp:
		__header.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__combatRoster.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__cardUpsert.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__cardMove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		data[6].state = PB_SERVICE_STATE.FILLED
		__cardPatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__zoneReorder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__cardRemove.value = CardRemoveOp.new()
		return __cardRemove.value

	var __cardPatch: PBField
	func has_cardPatch() -> bool:
		return data[7].state == PB_SERVICE_STATE.FILLED
	func get_cardPatch() -> CardPatchOp:
		return __cardPatch.value
	func clear_cardPatch() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__cardPatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_cardPatch() -> CardPatchOp:
		__header.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__combatRoster.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__cardUpsert.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__cardMove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__cardRemove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		data[7].state = PB_SERVICE_STATE.FILLED
		__zoneReorder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__cardPatch.value = CardPatchOp.new()
		return __cardPatch.value

	var __zoneReorder: PBField
	func has_zoneReorder() -> bool:
		return data[8].state == PB_SERVICE_STATE.FILLED
	func get_zoneReorder() -> ZoneReorderOp:
		return __zoneReorder.value
	func clear_zoneReorder() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__zoneReorder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_zoneReorder() -> ZoneReorderOp:
		__header.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__combatRoster.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__player.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__cardUpsert.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__cardMove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__cardRemove.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__cardPatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
		data[7].state = PB_SERVICE_STATE.UNFILLED
		data[8].state = PB_SERVICE_STATE.FILLED
		__zoneReorder.value = ZoneReorderOp.new()
		return __zoneReorder.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class GameStateDeltaP:
	func _init():
		var service

		__gameId = PBField.new("gameId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __gameId
		data[__gameId.tag] = service

		__baseRevision = PBField.new("baseRevision", PB_DATA_TYPE.UINT64, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.UINT64])
		service = PBServiceField.new()
		service.field = __baseRevision
		data[__baseRevision.tag] = service

		__newRevision = PBField.new("newRevision", PB_DATA_TYPE.UINT64, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.UINT64])
		service = PBServiceField.new()
		service.field = __newRevision
		data[__newRevision.tag] = service

		var __ops_default: Array[StateDeltaOp] = []
		__ops = PBField.new("ops", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 4, true, __ops_default)
		service = PBServiceField.new()
		service.field = __ops
		service.func_ref = Callable(self, "add_ops")
		data[__ops.tag] = service

	var data = {}

	var __gameId: PBField
	func get_gameId() -> String:
		return __gameId.value
	func clear_gameId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__gameId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_gameId(value : String) -> void:
		__gameId.value = value

	var __baseRevision: PBField
	func get_baseRevision() -> int:
		return __baseRevision.value
	func clear_baseRevision() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__baseRevision.value = DEFAULT_VALUES_3[PB_DATA_TYPE.UINT64]
	func set_baseRevision(value : int) -> void:
		__baseRevision.value = value

	var __newRevision: PBField
	func get_newRevision() -> int:
		return __newRevision.value
	func clear_newRevision() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__newRevision.value = DEFAULT_VALUES_3[PB_DATA_TYPE.UINT64]
	func set_newRevision(value : int) -> void:
		__newRevision.value = value

	var __ops: PBField
	func get_ops() -> Array[StateDeltaOp]:
		return __ops.value
	func clear_ops() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__ops.value = []
	func add_ops() -> StateDeltaOp:
		var element = StateDeltaOp.new()
		__ops.value.append(element)
		return element

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class DraftState:
	func _init():
		var service

		__id = PBField.new("id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __id
		data[__id.tag] = service

		var __decklist_default: Array[String] = []
		__decklist = PBField.new("decklist", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 2, true, __decklist_default)
		service = PBServiceField.new()
		service.field = __decklist
		data[__decklist.tag] = service

		__completed = PBField.new("completed", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __completed
		data[__completed.tag] = service

		__playerId = PBField.new("playerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __playerId
		data[__playerId.tag] = service

		__pick_deadline_epoch_ms = PBField.new("pick_deadline_epoch_ms", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __pick_deadline_epoch_ms
		data[__pick_deadline_epoch_ms.tag] = service

		__pick_remaining_seconds = PBField.new("pick_remaining_seconds", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __pick_remaining_seconds
		data[__pick_remaining_seconds.tag] = service

		__pick_timeout_seconds = PBField.new("pick_timeout_seconds", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __pick_timeout_seconds
		data[__pick_timeout_seconds.tag] = service

		__auto_picked = PBField.new("auto_picked", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __auto_picked
		data[__auto_picked.tag] = service

		__round_number = PBField.new("round_number", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __round_number
		data[__round_number.tag] = service

		__pick_in_round = PBField.new("pick_in_round", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __pick_in_round
		data[__pick_in_round.tag] = service

		__cardFormat = PBField.new("cardFormat", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __cardFormat
		data[__cardFormat.tag] = service

	var data = {}

	var __id: PBField
	func get_id() -> String:
		return __id.value
	func clear_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_id(value : String) -> void:
		__id.value = value

	var __decklist: PBField
	func get_decklist() -> Array[String]:
		return __decklist.value
	func clear_decklist() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__decklist.value = []
	func add_decklist(value : String) -> void:
		__decklist.value.append(value)

	var __completed: PBField
	func get_completed() -> bool:
		return __completed.value
	func clear_completed() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__completed.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_completed(value : bool) -> void:
		__completed.value = value

	var __playerId: PBField
	func get_playerId() -> String:
		return __playerId.value
	func clear_playerId() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__playerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_playerId(value : String) -> void:
		__playerId.value = value

	var __pick_deadline_epoch_ms: PBField
	func get_pick_deadline_epoch_ms() -> int:
		return __pick_deadline_epoch_ms.value
	func clear_pick_deadline_epoch_ms() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__pick_deadline_epoch_ms.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_pick_deadline_epoch_ms(value : int) -> void:
		__pick_deadline_epoch_ms.value = value

	var __pick_remaining_seconds: PBField
	func get_pick_remaining_seconds() -> int:
		return __pick_remaining_seconds.value
	func clear_pick_remaining_seconds() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__pick_remaining_seconds.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_pick_remaining_seconds(value : int) -> void:
		__pick_remaining_seconds.value = value

	var __pick_timeout_seconds: PBField
	func get_pick_timeout_seconds() -> int:
		return __pick_timeout_seconds.value
	func clear_pick_timeout_seconds() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__pick_timeout_seconds.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_pick_timeout_seconds(value : int) -> void:
		__pick_timeout_seconds.value = value

	var __auto_picked: PBField
	func get_auto_picked() -> bool:
		return __auto_picked.value
	func clear_auto_picked() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__auto_picked.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_auto_picked(value : bool) -> void:
		__auto_picked.value = value

	var __round_number: PBField
	func get_round_number() -> int:
		return __round_number.value
	func clear_round_number() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__round_number.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_round_number(value : int) -> void:
		__round_number.value = value

	var __pick_in_round: PBField
	func get_pick_in_round() -> int:
		return __pick_in_round.value
	func clear_pick_in_round() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__pick_in_round.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_pick_in_round(value : int) -> void:
		__pick_in_round.value = value

	var __cardFormat: PBField
	func get_cardFormat():
		return __cardFormat.value
	func clear_cardFormat() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__cardFormat.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_cardFormat(value) -> void:
		__cardFormat.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum RankLadder {
	RANK_LADDER_UNSPECIFIED = 0,
	RANK_LADDER_CONSTRUCTED = 1,
	RANK_LADDER_DRAFT = 2
}

class RankInfoP:
	func _init():
		var service

		__rating = PBField.new("rating", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __rating
		data[__rating.tag] = service

		__rd = PBField.new("rd", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __rd
		data[__rd.tag] = service

		__tier = PBField.new("tier", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __tier
		data[__tier.tag] = service

		__division = PBField.new("division", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __division
		data[__division.tag] = service

		__wins = PBField.new("wins", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __wins
		data[__wins.tag] = service

		__losses = PBField.new("losses", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __losses
		data[__losses.tag] = service

		__provisional = PBField.new("provisional", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __provisional
		data[__provisional.tag] = service

	var data = {}

	var __rating: PBField
	func get_rating() -> int:
		return __rating.value
	func clear_rating() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__rating.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_rating(value : int) -> void:
		__rating.value = value

	var __rd: PBField
	func get_rd() -> int:
		return __rd.value
	func clear_rd() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__rd.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_rd(value : int) -> void:
		__rd.value = value

	var __tier: PBField
	func get_tier() -> String:
		return __tier.value
	func clear_tier() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__tier.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_tier(value : String) -> void:
		__tier.value = value

	var __division: PBField
	func get_division() -> String:
		return __division.value
	func clear_division() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__division.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_division(value : String) -> void:
		__division.value = value

	var __wins: PBField
	func get_wins() -> int:
		return __wins.value
	func clear_wins() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__wins.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_wins(value : int) -> void:
		__wins.value = value

	var __losses: PBField
	func get_losses() -> int:
		return __losses.value
	func clear_losses() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__losses.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_losses(value : int) -> void:
		__losses.value = value

	var __provisional: PBField
	func get_provisional() -> bool:
		return __provisional.value
	func clear_provisional() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__provisional.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_provisional(value : bool) -> void:
		__provisional.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class RankUpdateP:
	func _init():
		var service

		__ladder = PBField.new("ladder", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __ladder
		data[__ladder.tag] = service

		__oldRating = PBField.new("oldRating", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __oldRating
		data[__oldRating.tag] = service

		__newRating = PBField.new("newRating", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __newRating
		data[__newRating.tag] = service

		__delta = PBField.new("delta", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __delta
		data[__delta.tag] = service

		__oldTier = PBField.new("oldTier", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __oldTier
		data[__oldTier.tag] = service

		__oldDivision = PBField.new("oldDivision", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __oldDivision
		data[__oldDivision.tag] = service

		__newTier = PBField.new("newTier", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __newTier
		data[__newTier.tag] = service

		__newDivision = PBField.new("newDivision", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __newDivision
		data[__newDivision.tag] = service

		__promoted = PBField.new("promoted", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __promoted
		data[__promoted.tag] = service

		__demoted = PBField.new("demoted", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __demoted
		data[__demoted.tag] = service

		__provisional = PBField.new("provisional", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __provisional
		data[__provisional.tag] = service

	var data = {}

	var __ladder: PBField
	func get_ladder():
		return __ladder.value
	func clear_ladder() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__ladder.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_ladder(value) -> void:
		__ladder.value = value

	var __oldRating: PBField
	func get_oldRating() -> int:
		return __oldRating.value
	func clear_oldRating() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__oldRating.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_oldRating(value : int) -> void:
		__oldRating.value = value

	var __newRating: PBField
	func get_newRating() -> int:
		return __newRating.value
	func clear_newRating() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__newRating.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_newRating(value : int) -> void:
		__newRating.value = value

	var __delta: PBField
	func get_delta() -> int:
		return __delta.value
	func clear_delta() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__delta.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_delta(value : int) -> void:
		__delta.value = value

	var __oldTier: PBField
	func get_oldTier() -> String:
		return __oldTier.value
	func clear_oldTier() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__oldTier.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_oldTier(value : String) -> void:
		__oldTier.value = value

	var __oldDivision: PBField
	func get_oldDivision() -> String:
		return __oldDivision.value
	func clear_oldDivision() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__oldDivision.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_oldDivision(value : String) -> void:
		__oldDivision.value = value

	var __newTier: PBField
	func get_newTier() -> String:
		return __newTier.value
	func clear_newTier() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__newTier.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_newTier(value : String) -> void:
		__newTier.value = value

	var __newDivision: PBField
	func get_newDivision() -> String:
		return __newDivision.value
	func clear_newDivision() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__newDivision.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_newDivision(value : String) -> void:
		__newDivision.value = value

	var __promoted: PBField
	func get_promoted() -> bool:
		return __promoted.value
	func clear_promoted() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__promoted.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_promoted(value : bool) -> void:
		__promoted.value = value

	var __demoted: PBField
	func get_demoted() -> bool:
		return __demoted.value
	func clear_demoted() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__demoted.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_demoted(value : bool) -> void:
		__demoted.value = value

	var __provisional: PBField
	func get_provisional() -> bool:
		return __provisional.value
	func clear_provisional() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__provisional.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_provisional(value : bool) -> void:
		__provisional.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum RunFormat {
	RUN_FORMAT_UNSPECIFIED = 0,
	RUN_FORMAT_CONSTRUCTED = 1,
	RUN_FORMAT_DRAFT = 2,
	RUN_FORMAT_SEALED = 3,
	RUN_FORMAT_AI_GAUNTLET = 4
}

enum RunStatus {
	RUN_STATUS_UNSPECIFIED = 0,
	RUN_STATUS_ACTIVE = 1,
	RUN_STATUS_COMPLETED_TROPHY = 2,
	RUN_STATUS_ELIMINATED = 3,
	RUN_STATUS_RESIGNED = 4
}

class RunStateP:
	func _init():
		var service

		__runId = PBField.new("runId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __runId
		data[__runId.tag] = service

		__playerId = PBField.new("playerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __playerId
		data[__playerId.tag] = service

		__format = PBField.new("format", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __format
		data[__format.tag] = service

		__status = PBField.new("status", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __status
		data[__status.tag] = service

		__wins = PBField.new("wins", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __wins
		data[__wins.tag] = service

		__losses = PBField.new("losses", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __losses
		data[__losses.tag] = service

		var __activeDeck_default: Array[String] = []
		__activeDeck = PBField.new("activeDeck", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 7, true, __activeDeck_default)
		service = PBServiceField.new()
		service.field = __activeDeck
		data[__activeDeck.tag] = service

		var __draftPool_default: Array[String] = []
		__draftPool = PBField.new("draftPool", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 8, true, __draftPool_default)
		service = PBServiceField.new()
		service.field = __draftPool
		data[__draftPool.tag] = service

		var __matchIds_default: Array[String] = []
		__matchIds = PBField.new("matchIds", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 9, true, __matchIds_default)
		service = PBServiceField.new()
		service.field = __matchIds
		data[__matchIds.tag] = service

		__deckLocked = PBField.new("deckLocked", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __deckLocked
		data[__deckLocked.tag] = service

		__inQueue = PBField.new("inQueue", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __inQueue
		data[__inQueue.tag] = service

		__inMatch = PBField.new("inMatch", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __inMatch
		data[__inMatch.tag] = service

		__createdAtEpochMs = PBField.new("createdAtEpochMs", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __createdAtEpochMs
		data[__createdAtEpochMs.tag] = service

		__updatedAtEpochMs = PBField.new("updatedAtEpochMs", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 14, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __updatedAtEpochMs
		data[__updatedAtEpochMs.tag] = service

		__completedAtEpochMs = PBField.new("completedAtEpochMs", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 15, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __completedAtEpochMs
		data[__completedAtEpochMs.tag] = service

		__sourceDraftId = PBField.new("sourceDraftId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 16, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __sourceDraftId
		data[__sourceDraftId.tag] = service

		var __sideboard_default: Array[String] = []
		__sideboard = PBField.new("sideboard", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 17, true, __sideboard_default)
		service = PBServiceField.new()
		service.field = __sideboard
		data[__sideboard.tag] = service

		__bestOfThree = PBField.new("bestOfThree", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 18, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __bestOfThree
		data[__bestOfThree.tag] = service

		__cardFormat = PBField.new("cardFormat", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 19, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __cardFormat
		data[__cardFormat.tag] = service

		__aiDifficulty = PBField.new("aiDifficulty", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 20, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __aiDifficulty
		data[__aiDifficulty.tag] = service

		__vsAi = PBField.new("vsAi", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 21, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __vsAi
		data[__vsAi.tag] = service

	var data = {}

	var __runId: PBField
	func get_runId() -> String:
		return __runId.value
	func clear_runId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__runId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_runId(value : String) -> void:
		__runId.value = value

	var __playerId: PBField
	func get_playerId() -> String:
		return __playerId.value
	func clear_playerId() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__playerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_playerId(value : String) -> void:
		__playerId.value = value

	var __format: PBField
	func get_format():
		return __format.value
	func clear_format() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__format.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_format(value) -> void:
		__format.value = value

	var __status: PBField
	func get_status():
		return __status.value
	func clear_status() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__status.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_status(value) -> void:
		__status.value = value

	var __wins: PBField
	func get_wins() -> int:
		return __wins.value
	func clear_wins() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__wins.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_wins(value : int) -> void:
		__wins.value = value

	var __losses: PBField
	func get_losses() -> int:
		return __losses.value
	func clear_losses() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__losses.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_losses(value : int) -> void:
		__losses.value = value

	var __activeDeck: PBField
	func get_activeDeck() -> Array[String]:
		return __activeDeck.value
	func clear_activeDeck() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__activeDeck.value = []
	func add_activeDeck(value : String) -> void:
		__activeDeck.value.append(value)

	var __draftPool: PBField
	func get_draftPool() -> Array[String]:
		return __draftPool.value
	func clear_draftPool() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__draftPool.value = []
	func add_draftPool(value : String) -> void:
		__draftPool.value.append(value)

	var __matchIds: PBField
	func get_matchIds() -> Array[String]:
		return __matchIds.value
	func clear_matchIds() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__matchIds.value = []
	func add_matchIds(value : String) -> void:
		__matchIds.value.append(value)

	var __deckLocked: PBField
	func get_deckLocked() -> bool:
		return __deckLocked.value
	func clear_deckLocked() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__deckLocked.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_deckLocked(value : bool) -> void:
		__deckLocked.value = value

	var __inQueue: PBField
	func get_inQueue() -> bool:
		return __inQueue.value
	func clear_inQueue() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__inQueue.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_inQueue(value : bool) -> void:
		__inQueue.value = value

	var __inMatch: PBField
	func get_inMatch() -> bool:
		return __inMatch.value
	func clear_inMatch() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__inMatch.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_inMatch(value : bool) -> void:
		__inMatch.value = value

	var __createdAtEpochMs: PBField
	func get_createdAtEpochMs() -> int:
		return __createdAtEpochMs.value
	func clear_createdAtEpochMs() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__createdAtEpochMs.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_createdAtEpochMs(value : int) -> void:
		__createdAtEpochMs.value = value

	var __updatedAtEpochMs: PBField
	func get_updatedAtEpochMs() -> int:
		return __updatedAtEpochMs.value
	func clear_updatedAtEpochMs() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__updatedAtEpochMs.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_updatedAtEpochMs(value : int) -> void:
		__updatedAtEpochMs.value = value

	var __completedAtEpochMs: PBField
	func get_completedAtEpochMs() -> int:
		return __completedAtEpochMs.value
	func clear_completedAtEpochMs() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__completedAtEpochMs.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_completedAtEpochMs(value : int) -> void:
		__completedAtEpochMs.value = value

	var __sourceDraftId: PBField
	func get_sourceDraftId() -> String:
		return __sourceDraftId.value
	func clear_sourceDraftId() -> void:
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__sourceDraftId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_sourceDraftId(value : String) -> void:
		__sourceDraftId.value = value

	var __sideboard: PBField
	func get_sideboard() -> Array[String]:
		return __sideboard.value
	func clear_sideboard() -> void:
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__sideboard.value = []
	func add_sideboard(value : String) -> void:
		__sideboard.value.append(value)

	var __bestOfThree: PBField
	func get_bestOfThree() -> bool:
		return __bestOfThree.value
	func clear_bestOfThree() -> void:
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__bestOfThree.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_bestOfThree(value : bool) -> void:
		__bestOfThree.value = value

	var __cardFormat: PBField
	func get_cardFormat():
		return __cardFormat.value
	func clear_cardFormat() -> void:
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__cardFormat.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_cardFormat(value) -> void:
		__cardFormat.value = value

	var __aiDifficulty: PBField
	func get_aiDifficulty():
		return __aiDifficulty.value
	func clear_aiDifficulty() -> void:
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__aiDifficulty.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_aiDifficulty(value) -> void:
		__aiDifficulty.value = value

	var __vsAi: PBField
	func get_vsAi() -> bool:
		return __vsAi.value
	func clear_vsAi() -> void:
		data[21].state = PB_SERVICE_STATE.UNFILLED
		__vsAi.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_vsAi(value : bool) -> void:
		__vsAi.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class SealedPoolP:
	func _init():
		var service

		__poolId = PBField.new("poolId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __poolId
		data[__poolId.tag] = service

		__cardFormat = PBField.new("cardFormat", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __cardFormat
		data[__cardFormat.tag] = service

		var __poolCards_default: Array[String] = []
		__poolCards = PBField.new("poolCards", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 3, true, __poolCards_default)
		service = PBServiceField.new()
		service.field = __poolCards
		data[__poolCards.tag] = service

		__seed = PBField.new("seed", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __seed
		data[__seed.tag] = service

		__createdAtEpochMs = PBField.new("createdAtEpochMs", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __createdAtEpochMs
		data[__createdAtEpochMs.tag] = service

	var data = {}

	var __poolId: PBField
	func get_poolId() -> String:
		return __poolId.value
	func clear_poolId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__poolId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_poolId(value : String) -> void:
		__poolId.value = value

	var __cardFormat: PBField
	func get_cardFormat():
		return __cardFormat.value
	func clear_cardFormat() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__cardFormat.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_cardFormat(value) -> void:
		__cardFormat.value = value

	var __poolCards: PBField
	func get_poolCards() -> Array[String]:
		return __poolCards.value
	func clear_poolCards() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__poolCards.value = []
	func add_poolCards(value : String) -> void:
		__poolCards.value.append(value)

	var __seed: PBField
	func get_seed() -> int:
		return __seed.value
	func clear_seed() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__seed.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_seed(value : int) -> void:
		__seed.value = value

	var __createdAtEpochMs: PBField
	func get_createdAtEpochMs() -> int:
		return __createdAtEpochMs.value
	func clear_createdAtEpochMs() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__createdAtEpochMs.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_createdAtEpochMs(value : int) -> void:
		__createdAtEpochMs.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum SeriesPhase {
	SERIES_PHASE_UNSPECIFIED = 0,
	SERIES_PHASE_PLAYING = 1,
	SERIES_PHASE_SIDEBOARDING = 2,
	SERIES_PHASE_COMPLETED = 3
}

class SeriesStateP:
	func _init():
		var service

		__seriesId = PBField.new("seriesId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __seriesId
		data[__seriesId.tag] = service

		__seriesType = PBField.new("seriesType", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __seriesType
		data[__seriesType.tag] = service

		__bestOf = PBField.new("bestOf", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __bestOf
		data[__bestOf.tag] = service

		__currentGameNumber = PBField.new("currentGameNumber", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __currentGameNumber
		data[__currentGameNumber.tag] = service

		__playerWins = PBField.new("playerWins", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __playerWins
		data[__playerWins.tag] = service

		__opponentWins = PBField.new("opponentWins", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __opponentWins
		data[__opponentWins.tag] = service

		__phase = PBField.new("phase", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __phase
		data[__phase.tag] = service

		__nextStartingPlayerId = PBField.new("nextStartingPlayerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __nextStartingPlayerId
		data[__nextStartingPlayerId.tag] = service

		__seriesComplete = PBField.new("seriesComplete", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __seriesComplete
		data[__seriesComplete.tag] = service

		__seriesWin = PBField.new("seriesWin", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __seriesWin
		data[__seriesWin.tag] = service

	var data = {}

	var __seriesId: PBField
	func get_seriesId() -> String:
		return __seriesId.value
	func clear_seriesId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__seriesId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_seriesId(value : String) -> void:
		__seriesId.value = value

	var __seriesType: PBField
	func get_seriesType():
		return __seriesType.value
	func clear_seriesType() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__seriesType.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_seriesType(value) -> void:
		__seriesType.value = value

	var __bestOf: PBField
	func get_bestOf() -> int:
		return __bestOf.value
	func clear_bestOf() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__bestOf.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_bestOf(value : int) -> void:
		__bestOf.value = value

	var __currentGameNumber: PBField
	func get_currentGameNumber() -> int:
		return __currentGameNumber.value
	func clear_currentGameNumber() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__currentGameNumber.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_currentGameNumber(value : int) -> void:
		__currentGameNumber.value = value

	var __playerWins: PBField
	func get_playerWins() -> int:
		return __playerWins.value
	func clear_playerWins() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__playerWins.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_playerWins(value : int) -> void:
		__playerWins.value = value

	var __opponentWins: PBField
	func get_opponentWins() -> int:
		return __opponentWins.value
	func clear_opponentWins() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__opponentWins.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_opponentWins(value : int) -> void:
		__opponentWins.value = value

	var __phase: PBField
	func get_phase():
		return __phase.value
	func clear_phase() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__phase.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_phase(value) -> void:
		__phase.value = value

	var __nextStartingPlayerId: PBField
	func get_nextStartingPlayerId() -> String:
		return __nextStartingPlayerId.value
	func clear_nextStartingPlayerId() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__nextStartingPlayerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_nextStartingPlayerId(value : String) -> void:
		__nextStartingPlayerId.value = value

	var __seriesComplete: PBField
	func get_seriesComplete() -> bool:
		return __seriesComplete.value
	func clear_seriesComplete() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__seriesComplete.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_seriesComplete(value : bool) -> void:
		__seriesComplete.value = value

	var __seriesWin: PBField
	func get_seriesWin() -> bool:
		return __seriesWin.value
	func clear_seriesWin() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__seriesWin.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_seriesWin(value : bool) -> void:
		__seriesWin.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class SideboardStateP:
	func _init():
		var service

		__seriesId = PBField.new("seriesId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __seriesId
		data[__seriesId.tag] = service

		__nextGameNumber = PBField.new("nextGameNumber", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __nextGameNumber
		data[__nextGameNumber.tag] = service

		__playerWins = PBField.new("playerWins", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __playerWins
		data[__playerWins.tag] = service

		__opponentWins = PBField.new("opponentWins", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __opponentWins
		data[__opponentWins.tag] = service

		var __currentMainDeck_default: Array[String] = []
		__currentMainDeck = PBField.new("currentMainDeck", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 5, true, __currentMainDeck_default)
		service = PBServiceField.new()
		service.field = __currentMainDeck
		data[__currentMainDeck.tag] = service

		var __currentSideboard_default: Array[String] = []
		__currentSideboard = PBField.new("currentSideboard", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 6, true, __currentSideboard_default)
		service = PBServiceField.new()
		service.field = __currentSideboard
		data[__currentSideboard.tag] = service

		var __registeredMainDeck_default: Array[String] = []
		__registeredMainDeck = PBField.new("registeredMainDeck", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 7, true, __registeredMainDeck_default)
		service = PBServiceField.new()
		service.field = __registeredMainDeck
		data[__registeredMainDeck.tag] = service

		var __registeredSideboard_default: Array[String] = []
		__registeredSideboard = PBField.new("registeredSideboard", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 8, true, __registeredSideboard_default)
		service = PBServiceField.new()
		service.field = __registeredSideboard
		data[__registeredSideboard.tag] = service

		__minMainDeckSize = PBField.new("minMainDeckSize", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __minMainDeckSize
		data[__minMainDeckSize.tag] = service

		__maxMainDeckSize = PBField.new("maxMainDeckSize", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __maxMainDeckSize
		data[__maxMainDeckSize.tag] = service

		__maxSideboardSize = PBField.new("maxSideboardSize", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __maxSideboardSize
		data[__maxSideboardSize.tag] = service

		__maxCopiesPerCard = PBField.new("maxCopiesPerCard", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __maxCopiesPerCard
		data[__maxCopiesPerCard.tag] = service

		__isDraft = PBField.new("isDraft", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __isDraft
		data[__isDraft.tag] = service

		__deadlineEpochMs = PBField.new("deadlineEpochMs", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 14, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __deadlineEpochMs
		data[__deadlineEpochMs.tag] = service

		__remainingSeconds = PBField.new("remainingSeconds", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 15, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __remainingSeconds
		data[__remainingSeconds.tag] = service

		__playerReady = PBField.new("playerReady", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 16, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __playerReady
		data[__playerReady.tag] = service

		__opponentReady = PBField.new("opponentReady", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 17, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __opponentReady
		data[__opponentReady.tag] = service

		__youPlayFirstNext = PBField.new("youPlayFirstNext", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 18, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __youPlayFirstNext
		data[__youPlayFirstNext.tag] = service

		__errorMessage = PBField.new("errorMessage", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 19, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __errorMessage
		data[__errorMessage.tag] = service

		__rejected = PBField.new("rejected", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 20, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __rejected
		data[__rejected.tag] = service

	var data = {}

	var __seriesId: PBField
	func get_seriesId() -> String:
		return __seriesId.value
	func clear_seriesId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__seriesId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_seriesId(value : String) -> void:
		__seriesId.value = value

	var __nextGameNumber: PBField
	func get_nextGameNumber() -> int:
		return __nextGameNumber.value
	func clear_nextGameNumber() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__nextGameNumber.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_nextGameNumber(value : int) -> void:
		__nextGameNumber.value = value

	var __playerWins: PBField
	func get_playerWins() -> int:
		return __playerWins.value
	func clear_playerWins() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__playerWins.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_playerWins(value : int) -> void:
		__playerWins.value = value

	var __opponentWins: PBField
	func get_opponentWins() -> int:
		return __opponentWins.value
	func clear_opponentWins() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__opponentWins.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_opponentWins(value : int) -> void:
		__opponentWins.value = value

	var __currentMainDeck: PBField
	func get_currentMainDeck() -> Array[String]:
		return __currentMainDeck.value
	func clear_currentMainDeck() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__currentMainDeck.value = []
	func add_currentMainDeck(value : String) -> void:
		__currentMainDeck.value.append(value)

	var __currentSideboard: PBField
	func get_currentSideboard() -> Array[String]:
		return __currentSideboard.value
	func clear_currentSideboard() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__currentSideboard.value = []
	func add_currentSideboard(value : String) -> void:
		__currentSideboard.value.append(value)

	var __registeredMainDeck: PBField
	func get_registeredMainDeck() -> Array[String]:
		return __registeredMainDeck.value
	func clear_registeredMainDeck() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__registeredMainDeck.value = []
	func add_registeredMainDeck(value : String) -> void:
		__registeredMainDeck.value.append(value)

	var __registeredSideboard: PBField
	func get_registeredSideboard() -> Array[String]:
		return __registeredSideboard.value
	func clear_registeredSideboard() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__registeredSideboard.value = []
	func add_registeredSideboard(value : String) -> void:
		__registeredSideboard.value.append(value)

	var __minMainDeckSize: PBField
	func get_minMainDeckSize() -> int:
		return __minMainDeckSize.value
	func clear_minMainDeckSize() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__minMainDeckSize.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_minMainDeckSize(value : int) -> void:
		__minMainDeckSize.value = value

	var __maxMainDeckSize: PBField
	func get_maxMainDeckSize() -> int:
		return __maxMainDeckSize.value
	func clear_maxMainDeckSize() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__maxMainDeckSize.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_maxMainDeckSize(value : int) -> void:
		__maxMainDeckSize.value = value

	var __maxSideboardSize: PBField
	func get_maxSideboardSize() -> int:
		return __maxSideboardSize.value
	func clear_maxSideboardSize() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__maxSideboardSize.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_maxSideboardSize(value : int) -> void:
		__maxSideboardSize.value = value

	var __maxCopiesPerCard: PBField
	func get_maxCopiesPerCard() -> int:
		return __maxCopiesPerCard.value
	func clear_maxCopiesPerCard() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__maxCopiesPerCard.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_maxCopiesPerCard(value : int) -> void:
		__maxCopiesPerCard.value = value

	var __isDraft: PBField
	func get_isDraft() -> bool:
		return __isDraft.value
	func clear_isDraft() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__isDraft.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_isDraft(value : bool) -> void:
		__isDraft.value = value

	var __deadlineEpochMs: PBField
	func get_deadlineEpochMs() -> int:
		return __deadlineEpochMs.value
	func clear_deadlineEpochMs() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__deadlineEpochMs.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_deadlineEpochMs(value : int) -> void:
		__deadlineEpochMs.value = value

	var __remainingSeconds: PBField
	func get_remainingSeconds() -> int:
		return __remainingSeconds.value
	func clear_remainingSeconds() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__remainingSeconds.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_remainingSeconds(value : int) -> void:
		__remainingSeconds.value = value

	var __playerReady: PBField
	func get_playerReady() -> bool:
		return __playerReady.value
	func clear_playerReady() -> void:
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__playerReady.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_playerReady(value : bool) -> void:
		__playerReady.value = value

	var __opponentReady: PBField
	func get_opponentReady() -> bool:
		return __opponentReady.value
	func clear_opponentReady() -> void:
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__opponentReady.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_opponentReady(value : bool) -> void:
		__opponentReady.value = value

	var __youPlayFirstNext: PBField
	func get_youPlayFirstNext() -> bool:
		return __youPlayFirstNext.value
	func clear_youPlayFirstNext() -> void:
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__youPlayFirstNext.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_youPlayFirstNext(value : bool) -> void:
		__youPlayFirstNext.value = value

	var __errorMessage: PBField
	func get_errorMessage() -> String:
		return __errorMessage.value
	func clear_errorMessage() -> void:
		data[19].state = PB_SERVICE_STATE.UNFILLED
		__errorMessage.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_errorMessage(value : String) -> void:
		__errorMessage.value = value

	var __rejected: PBField
	func get_rejected() -> bool:
		return __rejected.value
	func clear_rejected() -> void:
		data[20].state = PB_SERVICE_STATE.UNFILLED
		__rejected.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_rejected(value : bool) -> void:
		__rejected.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum CosmeticCategoryP {
	COSMETIC_CATEGORY_UNSPECIFIED = 0,
	COSMETIC_CATEGORY_CARD_VARIANT = 1,
	COSMETIC_CATEGORY_FOIL_STYLE = 2,
	COSMETIC_CATEGORY_THEME = 3,
	COSMETIC_CATEGORY_CARD_BACK = 4,
	COSMETIC_CATEGORY_EMOTE = 5,
	COSMETIC_CATEGORY_CARD_FRAME = 6,
	COSMETIC_CATEGORY_PARALLAX = 7
}

enum PurchaseStatusP {
	PURCHASE_STATUS_UNSPECIFIED = 0,
	PURCHASE_STATUS_SUCCEEDED = 1,
	PURCHASE_STATUS_IDEMPOTENT_REPLAY = 2,
	PURCHASE_STATUS_INSUFFICIENT_BALANCE = 3,
	PURCHASE_STATUS_ALREADY_OWNED = 4,
	PURCHASE_STATUS_ITEM_NOT_FOUND = 5,
	PURCHASE_STATUS_INVALID_PROVIDER = 6,
	PURCHASE_STATUS_RECEIPT_INVALID = 7,
	PURCHASE_STATUS_IDEMPOTENCY_CONFLICT = 8,
	PURCHASE_STATUS_REJECTED = 9
}

class StoreItemP:
	func _init():
		var service

		__itemId = PBField.new("itemId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __itemId
		data[__itemId.tag] = service

		__category = PBField.new("category", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __category
		data[__category.tag] = service

		__displayName = PBField.new("displayName", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __displayName
		data[__displayName.tag] = service

		__description = PBField.new("description", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __description
		data[__description.tag] = service

		__faction = PBField.new("faction", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __faction
		data[__faction.tag] = service

		__shardPrice = PBField.new("shardPrice", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __shardPrice
		data[__shardPrice.tag] = service

		__featured = PBField.new("featured", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __featured
		data[__featured.tag] = service

		__starterFree = PBField.new("starterFree", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __starterFree
		data[__starterFree.tag] = service

		__owned = PBField.new("owned", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __owned
		data[__owned.tag] = service

		__equipped = PBField.new("equipped", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __equipped
		data[__equipped.tag] = service

		__entitlementKey = PBField.new("entitlementKey", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __entitlementKey
		data[__entitlementKey.tag] = service

		__targetId = PBField.new("targetId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __targetId
		data[__targetId.tag] = service

		__variantId = PBField.new("variantId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __variantId
		data[__variantId.tag] = service

		__foilStyle = PBField.new("foilStyle", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 14, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __foilStyle
		data[__foilStyle.tag] = service

		__previewAsset = PBField.new("previewAsset", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 15, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __previewAsset
		data[__previewAsset.tag] = service

		__accentHex = PBField.new("accentHex", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 16, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __accentHex
		data[__accentHex.tag] = service

		__textless = PBField.new("textless", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 17, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __textless
		data[__textless.tag] = service

		__parallaxEnabled = PBField.new("parallaxEnabled", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 18, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __parallaxEnabled
		data[__parallaxEnabled.tag] = service

	var data = {}

	var __itemId: PBField
	func get_itemId() -> String:
		return __itemId.value
	func clear_itemId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__itemId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_itemId(value : String) -> void:
		__itemId.value = value

	var __category: PBField
	func get_category():
		return __category.value
	func clear_category() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__category.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_category(value) -> void:
		__category.value = value

	var __displayName: PBField
	func get_displayName() -> String:
		return __displayName.value
	func clear_displayName() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__displayName.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_displayName(value : String) -> void:
		__displayName.value = value

	var __description: PBField
	func get_description() -> String:
		return __description.value
	func clear_description() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__description.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_description(value : String) -> void:
		__description.value = value

	var __faction: PBField
	func get_faction() -> String:
		return __faction.value
	func clear_faction() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__faction.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_faction(value : String) -> void:
		__faction.value = value

	var __shardPrice: PBField
	func get_shardPrice() -> int:
		return __shardPrice.value
	func clear_shardPrice() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__shardPrice.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_shardPrice(value : int) -> void:
		__shardPrice.value = value

	var __featured: PBField
	func get_featured() -> bool:
		return __featured.value
	func clear_featured() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__featured.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_featured(value : bool) -> void:
		__featured.value = value

	var __starterFree: PBField
	func get_starterFree() -> bool:
		return __starterFree.value
	func clear_starterFree() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__starterFree.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_starterFree(value : bool) -> void:
		__starterFree.value = value

	var __owned: PBField
	func get_owned() -> bool:
		return __owned.value
	func clear_owned() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__owned.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_owned(value : bool) -> void:
		__owned.value = value

	var __equipped: PBField
	func get_equipped() -> bool:
		return __equipped.value
	func clear_equipped() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__equipped.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_equipped(value : bool) -> void:
		__equipped.value = value

	var __entitlementKey: PBField
	func get_entitlementKey() -> String:
		return __entitlementKey.value
	func clear_entitlementKey() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__entitlementKey.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_entitlementKey(value : String) -> void:
		__entitlementKey.value = value

	var __targetId: PBField
	func get_targetId() -> String:
		return __targetId.value
	func clear_targetId() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__targetId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_targetId(value : String) -> void:
		__targetId.value = value

	var __variantId: PBField
	func get_variantId() -> String:
		return __variantId.value
	func clear_variantId() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__variantId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_variantId(value : String) -> void:
		__variantId.value = value

	var __foilStyle: PBField
	func get_foilStyle():
		return __foilStyle.value
	func clear_foilStyle() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__foilStyle.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_foilStyle(value) -> void:
		__foilStyle.value = value

	var __previewAsset: PBField
	func get_previewAsset() -> String:
		return __previewAsset.value
	func clear_previewAsset() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__previewAsset.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_previewAsset(value : String) -> void:
		__previewAsset.value = value

	var __accentHex: PBField
	func get_accentHex() -> String:
		return __accentHex.value
	func clear_accentHex() -> void:
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__accentHex.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_accentHex(value : String) -> void:
		__accentHex.value = value

	var __textless: PBField
	func get_textless() -> bool:
		return __textless.value
	func clear_textless() -> void:
		data[17].state = PB_SERVICE_STATE.UNFILLED
		__textless.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_textless(value : bool) -> void:
		__textless.value = value

	var __parallaxEnabled: PBField
	func get_parallaxEnabled() -> bool:
		return __parallaxEnabled.value
	func clear_parallaxEnabled() -> void:
		data[18].state = PB_SERVICE_STATE.UNFILLED
		__parallaxEnabled.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_parallaxEnabled(value : bool) -> void:
		__parallaxEnabled.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class StorePurchaseReceiptP:
	func _init():
		var service

		__transactionId = PBField.new("transactionId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __transactionId
		data[__transactionId.tag] = service

		__idempotencyKey = PBField.new("idempotencyKey", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __idempotencyKey
		data[__idempotencyKey.tag] = service

		__itemId = PBField.new("itemId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __itemId
		data[__itemId.tag] = service

		__providerId = PBField.new("providerId", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __providerId
		data[__providerId.tag] = service

		__shardsCharged = PBField.new("shardsCharged", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __shardsCharged
		data[__shardsCharged.tag] = service

		__balanceAfter = PBField.new("balanceAfter", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __balanceAfter
		data[__balanceAfter.tag] = service

		__purchasedAtEpochMs = PBField.new("purchasedAtEpochMs", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __purchasedAtEpochMs
		data[__purchasedAtEpochMs.tag] = service

	var data = {}

	var __transactionId: PBField
	func get_transactionId() -> String:
		return __transactionId.value
	func clear_transactionId() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__transactionId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_transactionId(value : String) -> void:
		__transactionId.value = value

	var __idempotencyKey: PBField
	func get_idempotencyKey() -> String:
		return __idempotencyKey.value
	func clear_idempotencyKey() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__idempotencyKey.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_idempotencyKey(value : String) -> void:
		__idempotencyKey.value = value

	var __itemId: PBField
	func get_itemId() -> String:
		return __itemId.value
	func clear_itemId() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__itemId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_itemId(value : String) -> void:
		__itemId.value = value

	var __providerId: PBField
	func get_providerId() -> String:
		return __providerId.value
	func clear_providerId() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__providerId.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_providerId(value : String) -> void:
		__providerId.value = value

	var __shardsCharged: PBField
	func get_shardsCharged() -> int:
		return __shardsCharged.value
	func clear_shardsCharged() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__shardsCharged.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_shardsCharged(value : int) -> void:
		__shardsCharged.value = value

	var __balanceAfter: PBField
	func get_balanceAfter() -> int:
		return __balanceAfter.value
	func clear_balanceAfter() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__balanceAfter.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_balanceAfter(value : int) -> void:
		__balanceAfter.value = value

	var __purchasedAtEpochMs: PBField
	func get_purchasedAtEpochMs() -> int:
		return __purchasedAtEpochMs.value
	func clear_purchasedAtEpochMs() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__purchasedAtEpochMs.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_purchasedAtEpochMs(value : int) -> void:
		__purchasedAtEpochMs.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

enum PrivateLobbyFormat {
	PRIVATE_LOBBY_FORMAT_UNSPECIFIED = 0,
	PRIVATE_LOBBY_CONSTRUCTED = 1,
	PRIVATE_LOBBY_DRAFT = 2
}

enum PrivateLobbyStatus {
	PRIVATE_LOBBY_STATUS_UNSPECIFIED = 0,
	PRIVATE_LOBBY_WAITING = 1,
	PRIVATE_LOBBY_STARTED = 2,
	PRIVATE_LOBBY_CANCELLED = 3,
	PRIVATE_LOBBY_EXPIRED = 4,
	PRIVATE_LOBBY_REJECTED = 5
}

class PrivateLobbyStateP:
	func _init():
		var service

		__room_code = PBField.new("room_code", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __room_code
		data[__room_code.tag] = service

		__format = PBField.new("format", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __format
		data[__format.tag] = service

		__best_of_three = PBField.new("best_of_three", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __best_of_three
		data[__best_of_three.tag] = service

		__allow_spectators = PBField.new("allow_spectators", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __allow_spectators
		data[__allow_spectators.tag] = service

		__status = PBField.new("status", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __status
		data[__status.tag] = service

		__host_display_name = PBField.new("host_display_name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __host_display_name
		data[__host_display_name.tag] = service

		__guest_display_name = PBField.new("guest_display_name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __guest_display_name
		data[__guest_display_name.tag] = service

		__match_id = PBField.new("match_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __match_id
		data[__match_id.tag] = service

		__draft_id = PBField.new("draft_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __draft_id
		data[__draft_id.tag] = service

		__expires_at_epoch_ms = PBField.new("expires_at_epoch_ms", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __expires_at_epoch_ms
		data[__expires_at_epoch_ms.tag] = service

		__error_message = PBField.new("error_message", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __error_message
		data[__error_message.tag] = service

		__is_host = PBField.new("is_host", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __is_host
		data[__is_host.tag] = service

		__card_format = PBField.new("card_format", PB_DATA_TYPE.ENUM, PB_RULE.OPTIONAL, 13, true, DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM])
		service = PBServiceField.new()
		service.field = __card_format
		data[__card_format.tag] = service

	var data = {}

	var __room_code: PBField
	func get_room_code() -> String:
		return __room_code.value
	func clear_room_code() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__room_code.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_room_code(value : String) -> void:
		__room_code.value = value

	var __format: PBField
	func get_format():
		return __format.value
	func clear_format() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__format.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_format(value) -> void:
		__format.value = value

	var __best_of_three: PBField
	func get_best_of_three() -> bool:
		return __best_of_three.value
	func clear_best_of_three() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__best_of_three.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_best_of_three(value : bool) -> void:
		__best_of_three.value = value

	var __allow_spectators: PBField
	func get_allow_spectators() -> bool:
		return __allow_spectators.value
	func clear_allow_spectators() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__allow_spectators.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_allow_spectators(value : bool) -> void:
		__allow_spectators.value = value

	var __status: PBField
	func get_status():
		return __status.value
	func clear_status() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__status.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_status(value) -> void:
		__status.value = value

	var __host_display_name: PBField
	func get_host_display_name() -> String:
		return __host_display_name.value
	func clear_host_display_name() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__host_display_name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_host_display_name(value : String) -> void:
		__host_display_name.value = value

	var __guest_display_name: PBField
	func get_guest_display_name() -> String:
		return __guest_display_name.value
	func clear_guest_display_name() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__guest_display_name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_guest_display_name(value : String) -> void:
		__guest_display_name.value = value

	var __match_id: PBField
	func get_match_id() -> String:
		return __match_id.value
	func clear_match_id() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__match_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_match_id(value : String) -> void:
		__match_id.value = value

	var __draft_id: PBField
	func get_draft_id() -> String:
		return __draft_id.value
	func clear_draft_id() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__draft_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_draft_id(value : String) -> void:
		__draft_id.value = value

	var __expires_at_epoch_ms: PBField
	func get_expires_at_epoch_ms() -> int:
		return __expires_at_epoch_ms.value
	func clear_expires_at_epoch_ms() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__expires_at_epoch_ms.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_expires_at_epoch_ms(value : int) -> void:
		__expires_at_epoch_ms.value = value

	var __error_message: PBField
	func get_error_message() -> String:
		return __error_message.value
	func clear_error_message() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__error_message.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_error_message(value : String) -> void:
		__error_message.value = value

	var __is_host: PBField
	func get_is_host() -> bool:
		return __is_host.value
	func clear_is_host() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__is_host.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_is_host(value : bool) -> void:
		__is_host.value = value

	var __card_format: PBField
	func get_card_format():
		return __card_format.value
	func clear_card_format() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__card_format.value = DEFAULT_VALUES_3[PB_DATA_TYPE.ENUM]
	func set_card_format(value) -> void:
		__card_format.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class SavedDeckP:
	func _init():
		var service

		__deck_id = PBField.new("deck_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __deck_id
		data[__deck_id.tag] = service

		__name = PBField.new("name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __name
		data[__name.tag] = service

		var __main_deck_default: Array[String] = []
		__main_deck = PBField.new("main_deck", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 3, true, __main_deck_default)
		service = PBServiceField.new()
		service.field = __main_deck
		data[__main_deck.tag] = service

		var __sideboard_default: Array[String] = []
		__sideboard = PBField.new("sideboard", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 4, true, __sideboard_default)
		service = PBServiceField.new()
		service.field = __sideboard
		data[__sideboard.tag] = service

		var __variant_preferences_default: Array[CardVariantPreferenceP] = []
		__variant_preferences = PBField.new("variant_preferences", PB_DATA_TYPE.MESSAGE, PB_RULE.REPEATED, 5, true, __variant_preferences_default)
		service = PBServiceField.new()
		service.field = __variant_preferences
		service.func_ref = Callable(self, "add_variant_preferences")
		data[__variant_preferences.tag] = service

		__created_at_epoch_ms = PBField.new("created_at_epoch_ms", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __created_at_epoch_ms
		data[__created_at_epoch_ms.tag] = service

		__updated_at_epoch_ms = PBField.new("updated_at_epoch_ms", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __updated_at_epoch_ms
		data[__updated_at_epoch_ms.tag] = service

	var data = {}

	var __deck_id: PBField
	func get_deck_id() -> String:
		return __deck_id.value
	func clear_deck_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__deck_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_deck_id(value : String) -> void:
		__deck_id.value = value

	var __name: PBField
	func get_name() -> String:
		return __name.value
	func clear_name() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_name(value : String) -> void:
		__name.value = value

	var __main_deck: PBField
	func get_main_deck() -> Array[String]:
		return __main_deck.value
	func clear_main_deck() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__main_deck.value = []
	func add_main_deck(value : String) -> void:
		__main_deck.value.append(value)

	var __sideboard: PBField
	func get_sideboard() -> Array[String]:
		return __sideboard.value
	func clear_sideboard() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__sideboard.value = []
	func add_sideboard(value : String) -> void:
		__sideboard.value.append(value)

	var __variant_preferences: PBField
	func get_variant_preferences() -> Array[CardVariantPreferenceP]:
		return __variant_preferences.value
	func clear_variant_preferences() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__variant_preferences.value = []
	func add_variant_preferences() -> CardVariantPreferenceP:
		var element = CardVariantPreferenceP.new()
		__variant_preferences.value.append(element)
		return element

	var __created_at_epoch_ms: PBField
	func get_created_at_epoch_ms() -> int:
		return __created_at_epoch_ms.value
	func clear_created_at_epoch_ms() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__created_at_epoch_ms.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_created_at_epoch_ms(value : int) -> void:
		__created_at_epoch_ms.value = value

	var __updated_at_epoch_ms: PBField
	func get_updated_at_epoch_ms() -> int:
		return __updated_at_epoch_ms.value
	func clear_updated_at_epoch_ms() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__updated_at_epoch_ms.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_updated_at_epoch_ms(value : int) -> void:
		__updated_at_epoch_ms.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class FactionStatP:
	func _init():
		var service

		__faction_code = PBField.new("faction_code", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __faction_code
		data[__faction_code.tag] = service

		__wins = PBField.new("wins", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __wins
		data[__wins.tag] = service

		__losses = PBField.new("losses", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __losses
		data[__losses.tag] = service

	var data = {}

	var __faction_code: PBField
	func get_faction_code() -> String:
		return __faction_code.value
	func clear_faction_code() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__faction_code.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_faction_code(value : String) -> void:
		__faction_code.value = value

	var __wins: PBField
	func get_wins() -> int:
		return __wins.value
	func clear_wins() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__wins.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_wins(value : int) -> void:
		__wins.value = value

	var __losses: PBField
	func get_losses() -> int:
		return __losses.value
	func clear_losses() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__losses.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_losses(value : int) -> void:
		__losses.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class MatchSummaryP:
	func _init():
		var service

		__match_id = PBField.new("match_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __match_id
		data[__match_id.tag] = service

		__game_type = PBField.new("game_type", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __game_type
		data[__game_type.tag] = service

		__started_at_epoch_ms = PBField.new("started_at_epoch_ms", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __started_at_epoch_ms
		data[__started_at_epoch_ms.tag] = service

		__ended_at_epoch_ms = PBField.new("ended_at_epoch_ms", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __ended_at_epoch_ms
		data[__ended_at_epoch_ms.tag] = service

		__turn_count = PBField.new("turn_count", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __turn_count
		data[__turn_count.tag] = service

		__winner_player_id = PBField.new("winner_player_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __winner_player_id
		data[__winner_player_id.tag] = service

		__player_won = PBField.new("player_won", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 7, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __player_won
		data[__player_won.tag] = service

		__opponent_name = PBField.new("opponent_name", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 8, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __opponent_name
		data[__opponent_name.tag] = service

		__end_reason = PBField.new("end_reason", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 9, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __end_reason
		data[__end_reason.tag] = service

		__has_replay = PBField.new("has_replay", PB_DATA_TYPE.BOOL, PB_RULE.OPTIONAL, 10, true, DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL])
		service = PBServiceField.new()
		service.field = __has_replay
		data[__has_replay.tag] = service

		__series_id = PBField.new("series_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 11, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __series_id
		data[__series_id.tag] = service

		__game_number = PBField.new("game_number", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 12, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __game_number
		data[__game_number.tag] = service

		var __player_factions_default: Array[String] = []
		__player_factions = PBField.new("player_factions", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 13, true, __player_factions_default)
		service = PBServiceField.new()
		service.field = __player_factions
		data[__player_factions.tag] = service

		var __opponent_factions_default: Array[String] = []
		__opponent_factions = PBField.new("opponent_factions", PB_DATA_TYPE.STRING, PB_RULE.REPEATED, 14, true, __opponent_factions_default)
		service = PBServiceField.new()
		service.field = __opponent_factions
		data[__opponent_factions.tag] = service

		__rank_delta = PBField.new("rank_delta", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 15, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __rank_delta
		data[__rank_delta.tag] = service

		__new_rank_tier = PBField.new("new_rank_tier", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 16, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __new_rank_tier
		data[__new_rank_tier.tag] = service

	var data = {}

	var __match_id: PBField
	func get_match_id() -> String:
		return __match_id.value
	func clear_match_id() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__match_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_match_id(value : String) -> void:
		__match_id.value = value

	var __game_type: PBField
	func get_game_type() -> String:
		return __game_type.value
	func clear_game_type() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__game_type.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_game_type(value : String) -> void:
		__game_type.value = value

	var __started_at_epoch_ms: PBField
	func get_started_at_epoch_ms() -> int:
		return __started_at_epoch_ms.value
	func clear_started_at_epoch_ms() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__started_at_epoch_ms.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_started_at_epoch_ms(value : int) -> void:
		__started_at_epoch_ms.value = value

	var __ended_at_epoch_ms: PBField
	func get_ended_at_epoch_ms() -> int:
		return __ended_at_epoch_ms.value
	func clear_ended_at_epoch_ms() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__ended_at_epoch_ms.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_ended_at_epoch_ms(value : int) -> void:
		__ended_at_epoch_ms.value = value

	var __turn_count: PBField
	func get_turn_count() -> int:
		return __turn_count.value
	func clear_turn_count() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__turn_count.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_turn_count(value : int) -> void:
		__turn_count.value = value

	var __winner_player_id: PBField
	func get_winner_player_id() -> String:
		return __winner_player_id.value
	func clear_winner_player_id() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__winner_player_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_winner_player_id(value : String) -> void:
		__winner_player_id.value = value

	var __player_won: PBField
	func get_player_won() -> bool:
		return __player_won.value
	func clear_player_won() -> void:
		data[7].state = PB_SERVICE_STATE.UNFILLED
		__player_won.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_player_won(value : bool) -> void:
		__player_won.value = value

	var __opponent_name: PBField
	func get_opponent_name() -> String:
		return __opponent_name.value
	func clear_opponent_name() -> void:
		data[8].state = PB_SERVICE_STATE.UNFILLED
		__opponent_name.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_opponent_name(value : String) -> void:
		__opponent_name.value = value

	var __end_reason: PBField
	func get_end_reason() -> String:
		return __end_reason.value
	func clear_end_reason() -> void:
		data[9].state = PB_SERVICE_STATE.UNFILLED
		__end_reason.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_end_reason(value : String) -> void:
		__end_reason.value = value

	var __has_replay: PBField
	func get_has_replay() -> bool:
		return __has_replay.value
	func clear_has_replay() -> void:
		data[10].state = PB_SERVICE_STATE.UNFILLED
		__has_replay.value = DEFAULT_VALUES_3[PB_DATA_TYPE.BOOL]
	func set_has_replay(value : bool) -> void:
		__has_replay.value = value

	var __series_id: PBField
	func get_series_id() -> String:
		return __series_id.value
	func clear_series_id() -> void:
		data[11].state = PB_SERVICE_STATE.UNFILLED
		__series_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_series_id(value : String) -> void:
		__series_id.value = value

	var __game_number: PBField
	func get_game_number() -> int:
		return __game_number.value
	func clear_game_number() -> void:
		data[12].state = PB_SERVICE_STATE.UNFILLED
		__game_number.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_game_number(value : int) -> void:
		__game_number.value = value

	var __player_factions: PBField
	func get_player_factions() -> Array[String]:
		return __player_factions.value
	func clear_player_factions() -> void:
		data[13].state = PB_SERVICE_STATE.UNFILLED
		__player_factions.value = []
	func add_player_factions(value : String) -> void:
		__player_factions.value.append(value)

	var __opponent_factions: PBField
	func get_opponent_factions() -> Array[String]:
		return __opponent_factions.value
	func clear_opponent_factions() -> void:
		data[14].state = PB_SERVICE_STATE.UNFILLED
		__opponent_factions.value = []
	func add_opponent_factions(value : String) -> void:
		__opponent_factions.value.append(value)

	var __rank_delta: PBField
	func get_rank_delta() -> int:
		return __rank_delta.value
	func clear_rank_delta() -> void:
		data[15].state = PB_SERVICE_STATE.UNFILLED
		__rank_delta.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_rank_delta(value : int) -> void:
		__rank_delta.value = value

	var __new_rank_tier: PBField
	func get_new_rank_tier() -> String:
		return __new_rank_tier.value
	func clear_new_rank_tier() -> void:
		data[16].state = PB_SERVICE_STATE.UNFILLED
		__new_rank_tier.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_new_rank_tier(value : String) -> void:
		__new_rank_tier.value = value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

class ReplayFrameP:
	func _init():
		var service

		__sequence = PBField.new("sequence", PB_DATA_TYPE.INT64, PB_RULE.OPTIONAL, 1, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT64])
		service = PBServiceField.new()
		service.field = __sequence
		data[__sequence.tag] = service

		__turn_number = PBField.new("turn_number", PB_DATA_TYPE.INT32, PB_RULE.OPTIONAL, 2, true, DEFAULT_VALUES_3[PB_DATA_TYPE.INT32])
		service = PBServiceField.new()
		service.field = __turn_number
		data[__turn_number.tag] = service

		__active_player_id = PBField.new("active_player_id", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 3, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __active_player_id
		data[__active_player_id.tag] = service

		__phase_label = PBField.new("phase_label", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 4, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __phase_label
		data[__phase_label.tag] = service

		__action_summary = PBField.new("action_summary", PB_DATA_TYPE.STRING, PB_RULE.OPTIONAL, 5, true, DEFAULT_VALUES_3[PB_DATA_TYPE.STRING])
		service = PBServiceField.new()
		service.field = __action_summary
		data[__action_summary.tag] = service

		__state = PBField.new("state", PB_DATA_TYPE.MESSAGE, PB_RULE.OPTIONAL, 6, true, DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE])
		service = PBServiceField.new()
		service.field = __state
		service.func_ref = Callable(self, "new_state")
		data[__state.tag] = service

	var data = {}

	var __sequence: PBField
	func get_sequence() -> int:
		return __sequence.value
	func clear_sequence() -> void:
		data[1].state = PB_SERVICE_STATE.UNFILLED
		__sequence.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT64]
	func set_sequence(value : int) -> void:
		__sequence.value = value

	var __turn_number: PBField
	func get_turn_number() -> int:
		return __turn_number.value
	func clear_turn_number() -> void:
		data[2].state = PB_SERVICE_STATE.UNFILLED
		__turn_number.value = DEFAULT_VALUES_3[PB_DATA_TYPE.INT32]
	func set_turn_number(value : int) -> void:
		__turn_number.value = value

	var __active_player_id: PBField
	func get_active_player_id() -> String:
		return __active_player_id.value
	func clear_active_player_id() -> void:
		data[3].state = PB_SERVICE_STATE.UNFILLED
		__active_player_id.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_active_player_id(value : String) -> void:
		__active_player_id.value = value

	var __phase_label: PBField
	func get_phase_label() -> String:
		return __phase_label.value
	func clear_phase_label() -> void:
		data[4].state = PB_SERVICE_STATE.UNFILLED
		__phase_label.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_phase_label(value : String) -> void:
		__phase_label.value = value

	var __action_summary: PBField
	func get_action_summary() -> String:
		return __action_summary.value
	func clear_action_summary() -> void:
		data[5].state = PB_SERVICE_STATE.UNFILLED
		__action_summary.value = DEFAULT_VALUES_3[PB_DATA_TYPE.STRING]
	func set_action_summary(value : String) -> void:
		__action_summary.value = value

	var __state: PBField
	func get_state() -> GameStateP:
		return __state.value
	func clear_state() -> void:
		data[6].state = PB_SERVICE_STATE.UNFILLED
		__state.value = DEFAULT_VALUES_3[PB_DATA_TYPE.MESSAGE]
	func new_state() -> GameStateP:
		__state.value = GameStateP.new()
		return __state.value

	func _to_string() -> String:
		return PBPacker.message_to_string(data)

	func to_bytes() -> PackedByteArray:
		return PBPacker.pack_message(data)

	func from_bytes(bytes : PackedByteArray, offset : int = 0, limit : int = -1) -> int:
		var cur_limit = bytes.size()
		if limit != -1:
			cur_limit = limit
		var result = PBPacker.unpack_message(data, bytes, offset, cur_limit)
		if result == cur_limit:
			if PBPacker.check_required(data):
				if limit == -1:
					return PB_ERR.NO_ERRORS
			else:
				return PB_ERR.REQUIRED_FIELDS
		elif limit == -1 && result > 0:
			return PB_ERR.PARSE_INCOMPLETE
		return result

################ USER DATA END #################
