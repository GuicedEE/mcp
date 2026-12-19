// SPDX-License-Identifier: Apache-2.0
package com.guicedee.mcp.capabilities.schema;

import tools.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.List;

public final class SimpleSchemaValidator {
    private SimpleSchemaValidator() {
    }

    public static List<String> validate(JsonNode schema, JsonNode value) {
        List<String> errors = new ArrayList<>();
        validate(schema, value, "$", errors);
        return errors;
    }

    private static void validate(JsonNode schema, JsonNode value, String path, List<String> errors) {
        if (schema == null || !schema.isObject()) {
            errors.add(path + ":schema-object-required");
            return;
        }

        String type = schema.has("type") ? schema.get("type").asText() : "object";
        switch (type) {
            case "object" -> validateObject(schema, value, path, errors);
            case "string" -> {
                if (!value.isTextual()) {
                    errors.add(path + ":expected-string");
                }
            }
            case "number" -> {
                if (!value.isNumber()) {
                    errors.add(path + ":expected-number");
                }
            }
            case "integer" -> {
                if (!value.isIntegralNumber()) {
                    errors.add(path + ":expected-integer");
                }
            }
            case "boolean" -> {
                if (!value.isBoolean()) {
                    errors.add(path + ":expected-boolean");
                }
            }
            case "array" -> validateArray(schema, value, path, errors);
            default -> errors.add(path + ":unsupported-type-" + type);
        }
    }

    private static void validateObject(JsonNode schema, JsonNode value, String path, List<String> errors) {
        if (!value.isObject()) {
            errors.add(path + ":expected-object");
            return;
        }

        JsonNode required = schema.get("required");
        if (required != null && required.isArray()) {
            for (JsonNode requiredField : required) {
                String field = requiredField.asText();
                if (!value.has(field)) {
                    errors.add(path + ":missing-required-" + field);
                }
            }
        }

        JsonNode properties = schema.get("properties");
        if (properties != null && properties.isObject()) {
            properties.propertyNames().forEach(field -> {
                JsonNode propertySchema = properties.get(field);
                JsonNode propertyValue = value.get(field);
                if (propertyValue != null) {
                    validate(propertySchema, propertyValue, path + "." + field, errors);
                }
            });
        }

        JsonNode additional = schema.get("additionalProperties");
        if (additional != null && additional.isBoolean() && !additional.asBoolean() && properties != null && properties.isObject()) {
            value.propertyNames().forEach(field -> {
                if (!properties.has(field)) {
                    errors.add(path + ":unexpected-field-" + field);
                }
            });
        }
    }

    private static void validateArray(JsonNode schema, JsonNode value, String path, List<String> errors) {
        if (!value.isArray()) {
            errors.add(path + ":expected-array");
            return;
        }

        JsonNode itemSchema = schema.get("items");
        if (itemSchema == null) {
            return;
        }
        int index = 0;
        for (JsonNode item : value) {
            validate(itemSchema, item, path + "[" + index + "]", errors);
            index++;
        }
    }
}
