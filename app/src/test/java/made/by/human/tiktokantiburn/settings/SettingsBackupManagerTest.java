package made.by.human.tiktokantiburn.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SettingsBackupManagerTest {

    @Test
    public void exportAll_preservesAllKeysAndTypesWithoutManualList() {
        Map<String, Object> service = new HashMap<>();
        service.put("TriggerPacketName", "com.zhiliaoapp.musically");
        service.put("HideOnTouch", true);
        service.put("DefaultElementHeight", 80);
        service.put("SomeLong", 1234567890123L);
        service.put("CustomFutureKey", "dynamic");

        Map<String, Object> additional = new HashMap<>();
        additional.put("GoogleHelpers", false);

        Map<String, Object> module = new HashMap<>();
        module.put("TopPaneAlpha", 100f);
        module.put("ElementsModifiers", new HashSet<>(Arrays.asList("a", "b")));

        String json = SettingsBackupManager.exportAll(service, additional, module);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();

        assertEquals("all", root.get("saveType").getAsString());
        assertTrue(root.has("Service"));
        assertTrue(root.has("Additional"));
        assertTrue(root.has("Module"));

        JsonObject types = root.getAsJsonObject("_types");
        Map<String, Object> decodedService = SettingsBackupManager.decodeSection(
                root.getAsJsonObject("Service"),
                types.getAsJsonObject("Service"),
                null
        );
        assertEquals("com.zhiliaoapp.musically", decodedService.get("TriggerPacketName"));
        assertEquals(true, decodedService.get("HideOnTouch"));
        assertEquals(80, decodedService.get("DefaultElementHeight"));
        assertEquals(1234567890123L, decodedService.get("SomeLong"));
        assertEquals("dynamic", decodedService.get("CustomFutureKey"));

        Map<String, Object> decodedModule = SettingsBackupManager.decodeSection(
                root.getAsJsonObject("Module"),
                types.getAsJsonObject("Module"),
                null
        );
        assertTrue(decodedModule.get("TopPaneAlpha") instanceof Float);
        assertEquals(100f, (Float) decodedModule.get("TopPaneAlpha"), 0.001f);
        assertEquals(new HashSet<>(Arrays.asList("a", "b")), decodedModule.get("ElementsModifiers"));
    }

    @Test
    public void decodeSection_infersTypesWithoutMetadata() {
        JsonObject section = JsonParser.parseString(
                "{\"TopPaneAlpha\": 75, \"HideOnTouch\": true, \"Title\": \"abc\", \"SetKey\": [\"x\", \"y\"]}"
        ).getAsJsonObject();

        Map<String, Object> existing = new HashMap<>();
        existing.put("TopPaneAlpha", 100f);

        Map<String, Object> decoded = SettingsBackupManager.decodeSection(section, null, existing);
        assertTrue(decoded.get("TopPaneAlpha") instanceof Float);
        assertEquals(75f, (Float) decoded.get("TopPaneAlpha"), 0.001f);
        assertEquals(true, decoded.get("HideOnTouch"));
        assertEquals("abc", decoded.get("Title"));
        assertEquals(new HashSet<>(Arrays.asList("x", "y")), decoded.get("SetKey"));
    }

    @Test
    public void exportBlocks_formatsExpectedStructureAndResolvesUnsetHideTime() {
        String rawBlocks = "[{\"width\":100,\"height\":50,\"x\":10,\"y\":20,\"radius\":5,\"alpha\":1.0,\"hideTime\":0},"
                + "{\"width\":200,\"height\":80,\"x\":0,\"y\":0,\"radius\":0,\"alpha\":0.5,\"hideTime\":3000}]";
        String json = SettingsBackupManager.exportBlocks(rawBlocks, 5000);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();

        assertEquals("blocks", root.get("saveType").getAsString());
        JsonArray data = root.getAsJsonArray("data");
        assertEquals(2, data.size());
        assertEquals(100, data.get(0).getAsJsonObject().get("width").getAsInt());
        assertEquals(5000, data.get(0).getAsJsonObject().get("hideTime").getAsInt());
        assertEquals(3000, data.get(1).getAsJsonObject().get("hideTime").getAsInt());
    }

    @Test
    public void exportBlocks_handlesEmptyOrNullBlockList() {
        String json = SettingsBackupManager.exportBlocks(null, 5000);
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();

        assertEquals("blocks", root.get("saveType").getAsString());
        assertEquals(0, root.getAsJsonArray("data").size());
    }
}
