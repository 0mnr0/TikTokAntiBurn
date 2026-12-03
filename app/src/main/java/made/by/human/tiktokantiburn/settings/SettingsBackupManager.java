package made.by.human.tiktokantiburn.settings;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import made.by.human.tiktokantiburn.BlockInfo;

public final class SettingsBackupManager {

    public static final String SAVE_TYPE_ALL = "all";
    public static final String SAVE_TYPE_BLOCKS = "blocks";

    private static final String KEY_SAVE_TYPE = "saveType";
    private static final String KEY_SERVICE = "Service";
    private static final String KEY_ADDITIONAL = "Additional";
    private static final String KEY_MODULE = "Module";
    private static final String KEY_TYPES = "_types";
    private static final String KEY_DATA = "data";
    private static final String KEY_BLOCK_LIST = "block_list";

    private static final String TYPE_BOOLEAN = "boolean";
    private static final String TYPE_INT = "int";
    private static final String TYPE_LONG = "long";
    private static final String TYPE_FLOAT = "float";
    private static final String TYPE_STRING = "string";
    private static final String TYPE_STRING_SET = "stringset";

    private static final Gson GSON = new Gson();
    private static final Gson GSON_PRETTY = new GsonBuilder().setPrettyPrinting().create();
    private static final Type BLOCK_LIST_TYPE = new TypeToken<List<BlockInfo>>() {}.getType();

    private SettingsBackupManager() {}

    public static String exportAllToJson(Context ctx) {
        return exportAll(
                Settings.Service.getPrefs(ctx).getAll(),
                Settings.Iternal.getPrefs(ctx).getAll(),
                Settings.Module.getPrefs(ctx).getAll()
        );
    }

    static String exportAll(
            Map<String, ?> serviceMap,
            Map<String, ?> additionalMap,
            Map<String, ?> moduleMap
    ) {
        JsonObject root = new JsonObject();
        root.addProperty(KEY_SAVE_TYPE, SAVE_TYPE_ALL);

        JsonObject types = new JsonObject();
        root.add(KEY_SERVICE, encodeSection(serviceMap, types, KEY_SERVICE));
        root.add(KEY_ADDITIONAL, encodeSection(additionalMap, types, KEY_ADDITIONAL));
        root.add(KEY_MODULE, encodeSection(moduleMap, types, KEY_MODULE));
        root.add(KEY_TYPES, types);

        return GSON_PRETTY.toJson(root);
    }

    public static String exportBlocksToJson(Context ctx) {
        String blockListJson = Settings.Service.getString(ctx, KEY_BLOCK_LIST, null);
        int defaultHideTime = Settings.Service.getInt(
                ctx,
                Settings.Service.KEY_DEFAULT_VISIBILITY_TIMER,
                BlockInfo.DEFAULT_HIDE_TIME
        );
        if (defaultHideTime <= 0) {
            defaultHideTime = BlockInfo.DEFAULT_HIDE_TIME;
        }
        return exportBlocks(blockListJson, defaultHideTime);
    }

    static String exportBlocks(String blockListJson, int defaultHideTime) {
        JsonObject root = new JsonObject();
        root.addProperty(KEY_SAVE_TYPE, SAVE_TYPE_BLOCKS);

        JsonArray dataArray = new JsonArray();
        if (blockListJson != null && !blockListJson.trim().isEmpty()) {
            List<BlockInfo> blockList = GSON.fromJson(blockListJson, BLOCK_LIST_TYPE);
            if (blockList != null) {
                for (BlockInfo block : blockList) {
                    if (block.hideTime <= 0) {
                        block.hideTime = defaultHideTime > 0 ? defaultHideTime : BlockInfo.DEFAULT_HIDE_TIME;
                    }
                }
                dataArray = GSON.toJsonTree(blockList, BLOCK_LIST_TYPE).getAsJsonArray();
            }
        }
        root.add(KEY_DATA, dataArray);

        return GSON_PRETTY.toJson(root);
    }

    public static String importFromJson(Context ctx, String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("Empty JSON");
        }

        JsonElement rootElement = JsonParser.parseString(json);
        if (!rootElement.isJsonObject()) {
            throw new IllegalArgumentException("Root JSON must be an object");
        }

        JsonObject root = rootElement.getAsJsonObject();
        JsonElement saveTypeEl = root.get(KEY_SAVE_TYPE);
        if (saveTypeEl == null || !saveTypeEl.isJsonPrimitive() || !saveTypeEl.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Missing saveType");
        }

        String saveType = saveTypeEl.getAsString();
        if (SAVE_TYPE_BLOCKS.equals(saveType)) {
            importBlocks(ctx, root);
            return SAVE_TYPE_BLOCKS;
        } else if (SAVE_TYPE_ALL.equals(saveType)) {
            importAll(ctx, root);
            DefaultSettings.Setup(ctx);
            return SAVE_TYPE_ALL;
        } else {
            throw new IllegalArgumentException("Unsupported saveType: " + saveType);
        }
    }

    private static void importBlocks(Context ctx, JsonObject root) {
        JsonElement dataEl = root.get(KEY_DATA);
        if (dataEl == null || !dataEl.isJsonArray()) {
            throw new IllegalArgumentException("Missing or invalid 'data' array");
        }

        List<BlockInfo> blockList = GSON.fromJson(dataEl, BLOCK_LIST_TYPE);
        if (blockList == null) {
            throw new IllegalArgumentException("Invalid blocks list");
        }

        Settings.Service.setString(ctx, KEY_BLOCK_LIST, GSON.toJson(blockList));
    }

    private static void importAll(Context ctx, JsonObject root) {
        JsonObject typesRoot = root.has(KEY_TYPES) && root.get(KEY_TYPES).isJsonObject()
                ? root.getAsJsonObject(KEY_TYPES)
                : null;

        importSectionIfPresent(root, KEY_SERVICE, Settings.Service.getPrefs(ctx), typesRoot, KEY_SERVICE);

        if (root.has(KEY_ADDITIONAL)) {
            importSectionIfPresent(root, KEY_ADDITIONAL, Settings.Iternal.getPrefs(ctx), typesRoot, KEY_ADDITIONAL);
        } else if (root.has("Internal")) {
            importSectionIfPresent(root, "Internal", Settings.Iternal.getPrefs(ctx), typesRoot, "Internal");
        } else if (root.has("InAppSettings")) {
            importSectionIfPresent(root, "InAppSettings", Settings.Iternal.getPrefs(ctx), typesRoot, "InAppSettings");
        }

        if (root.has(KEY_MODULE)) {
            importSectionIfPresent(root, KEY_MODULE, Settings.Module.getPrefs(ctx), typesRoot, KEY_MODULE);
        } else if (root.has("ModuleSettings")) {
            importSectionIfPresent(root, "ModuleSettings", Settings.Module.getPrefs(ctx), typesRoot, "ModuleSettings");
        }
    }

    private static void importSectionIfPresent(
            JsonObject root,
            String sectionKey,
            SharedPreferences prefs,
            JsonObject typesRoot,
            String typesKey
    ) {
        if (!root.has(sectionKey) || !root.get(sectionKey).isJsonObject()) {
            return;
        }

        JsonObject sectionObj = root.getAsJsonObject(sectionKey);
        JsonObject sectionTypes = typesRoot != null && typesRoot.has(typesKey) && typesRoot.get(typesKey).isJsonObject()
                ? typesRoot.getAsJsonObject(typesKey)
                : null;

        Map<String, Object> decoded = decodeSection(sectionObj, sectionTypes, prefs.getAll());
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        for (Map.Entry<String, Object> entry : decoded.entrySet()) {
            writePreference(editor, entry.getKey(), entry.getValue());
        }
        editor.commit();
    }

    private static JsonObject encodeSection(Map<String, ?> source, JsonObject typesRoot, String sectionName) {
        JsonObject sectionObj = new JsonObject();
        JsonObject sectionTypes = new JsonObject();

        if (source != null) {
            for (Map.Entry<String, ?> entry : source.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                if (key == null || value == null) {
                    continue;
                }

                if (value instanceof Boolean) {
                    sectionObj.addProperty(key, (Boolean) value);
                    sectionTypes.addProperty(key, TYPE_BOOLEAN);
                } else if (value instanceof Integer) {
                    sectionObj.addProperty(key, (Integer) value);
                    sectionTypes.addProperty(key, TYPE_INT);
                } else if (value instanceof Long) {
                    sectionObj.addProperty(key, (Long) value);
                    sectionTypes.addProperty(key, TYPE_LONG);
                } else if (value instanceof Float) {
                    sectionObj.addProperty(key, (Float) value);
                    sectionTypes.addProperty(key, TYPE_FLOAT);
                } else if (value instanceof String) {
                    sectionObj.addProperty(key, (String) value);
                    sectionTypes.addProperty(key, TYPE_STRING);
                } else if (value instanceof Set<?>) {
                    JsonArray array = new JsonArray();
                    for (Object item : (Set<?>) value) {
                        if (item != null) {
                            array.add(String.valueOf(item));
                        }
                    }
                    sectionObj.add(key, array);
                    sectionTypes.addProperty(key, TYPE_STRING_SET);
                }
            }
        }

        typesRoot.add(sectionName, sectionTypes);
        return sectionObj;
    }

    static Map<String, Object> decodeSection(
            JsonObject sectionObj,
            JsonObject sectionTypes,
            Map<String, ?> existingPrefs
    ) {
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : sectionObj.entrySet()) {
            String key = entry.getKey();
            JsonElement element = entry.getValue();
            if (element == null || element.isJsonNull()) {
                continue;
            }

            String explicitType = sectionTypes != null && sectionTypes.has(key) && sectionTypes.get(key).isJsonPrimitive()
                    ? sectionTypes.get(key).getAsString()
                    : null;

            Object decoded = decodeValue(element, explicitType, existingPrefs != null ? existingPrefs.get(key) : null);
            if (decoded != null) {
                result.put(key, decoded);
            }
        }
        return result;
    }

    private static Object decodeValue(JsonElement element, String explicitType, Object existingValue) {
        if (explicitType != null) {
            switch (explicitType) {
                case TYPE_BOOLEAN:
                    return element.getAsBoolean();
                case TYPE_INT:
                    return element.getAsInt();
                case TYPE_LONG:
                    return element.getAsLong();
                case TYPE_FLOAT:
                    return element.getAsFloat();
                case TYPE_STRING:
                    return element.getAsString();
                case TYPE_STRING_SET:
                    return toStringSet(element);
            }
        }

        if (element.isJsonArray()) {
            return toStringSet(element);
        }
        if (!element.isJsonPrimitive()) {
            return null;
        }

        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (primitive.isBoolean()) {
            return primitive.getAsBoolean();
        }
        if (primitive.isString()) {
            return primitive.getAsString();
        }
        if (primitive.isNumber()) {
            if (existingValue instanceof Float) {
                return primitive.getAsFloat();
            }
            if (existingValue instanceof Long) {
                return primitive.getAsLong();
            }
            if (existingValue instanceof Integer) {
                return primitive.getAsInt();
            }

            String raw = primitive.getAsString();
            if (raw.contains(".") || raw.contains("e") || raw.contains("E")) {
                return primitive.getAsFloat();
            }
            long asLong = primitive.getAsLong();
            if (asLong >= Integer.MIN_VALUE && asLong <= Integer.MAX_VALUE) {
                return (int) asLong;
            }
            return asLong;
        }
        return null;
    }

    private static Set<String> toStringSet(JsonElement element) {
        Set<String> set = new HashSet<>();
        if (element.isJsonArray()) {
            for (JsonElement item : element.getAsJsonArray()) {
                if (item != null && !item.isJsonNull()) {
                    set.add(item.getAsString());
                }
            }
        }
        return set;
    }

    @SuppressWarnings("unchecked")
    private static void writePreference(SharedPreferences.Editor editor, String key, Object value) {
        if (value instanceof Boolean) {
            editor.putBoolean(key, (Boolean) value);
        } else if (value instanceof Integer) {
            editor.putInt(key, (Integer) value);
        } else if (value instanceof Long) {
            editor.putLong(key, (Long) value);
        } else if (value instanceof Float) {
            editor.putFloat(key, (Float) value);
        } else if (value instanceof String) {
            editor.putString(key, (String) value);
        } else if (value instanceof Set<?>) {
            editor.putStringSet(key, (Set<String>) value);
        }
    }
}
