package dev.kizuna.meridian.evoker.verification;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.kizuna.meridian.technique.protocol.pb.TechniqueMessages.ElementalInfusion;
import dev.kizuna.meridian.technique.protocol.pb.TechniqueMessages.TechniqueCatalog;
import dev.kizuna.meridian.technique.protocol.pb.TechniqueMessages.TechniqueDefinition;
import dev.kizuna.meridian.technique.protocol.pb.TechniqueMessages.TechniqueEffect;
import dev.kizuna.meridian.technique.server.TechniqueScrollCatalog;
import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** 正式包的声音、字幕、语言、状态图标、卷轴美术、功法图标与附伤伤害类型逐项对上目录，且不带任何 Java 入口。 */
public final class EvokerResourcesTest {
    private static final String ASSETS = "assets/" + EvokerContent.NAMESPACE + "/";
    private static final String PREFIX = EvokerContent.NAMESPACE + ":";
    private static final List<String> LANGUAGES = List.of("zh_cn", "en_us");
    private static final int ICON_PIXELS = 18;
    private static final int SCROLL_PIXELS = 32;
    private static final int BACKGROUND_WIDTH = 1536;
    private static final int BACKGROUND_HEIGHT = 1024;
    private static final int TECHNIQUE_ICON_PIXELS = 32;
    private static final int LARGE_TECHNIQUE_ICON_PIXELS = 64;
    /** 附伤伤害类型按行进 Damage 的伤害种类标签：金切割、土钝击、火灼热、水寒冷、木雷电。 */
    private static final Map<String, String> INFUSION_KINDS = Map.of(
            "metal", "cutting", "earth", "blunt", "fire", "heat", "water", "cold", "wood", "electric");
    /** 附伤不再击退（追加击退由附行自己给），也不受主击刚留下的无敌帧拦截。 */
    private static final List<String> INFUSION_VANILLA_TAGS = List.of("no_knockback", "bypasses_cooldown");
    /** 用户定：附伤不进原版着火、冻伤标签，免得防火药水、皮革靴之类的原版免疫把附伤整条免掉。 */
    private static final List<String> INFUSION_EXCLUDED_TAGS = List.of("is_fire", "is_freezing");

    @Test
    public void everyCatalogSoundResolvesWithSubtitles() throws IOException {
        // 目录只写本仓事件；每个事件在 sounds.json 里指向原版事件、通用音效库的事件或本仓 OGG，并带中英字幕。
        JsonObject sounds = json(ASSETS + "sounds.json");
        Set<String> used = soundEvents(EvokerContent.catalog());
        assertEquals(used, new TreeSet<>(sounds.keySet()));
        for (String event : used) {
            JsonObject entry = sounds.getAsJsonObject(event);
            String subtitle = entry.get("subtitle").getAsString();
            assertEquals("subtitles." + EvokerContent.NAMESPACE + "." + event, subtitle);
            assertLanguageKey(subtitle);
            for (JsonElement element : entry.getAsJsonArray("sounds")) {
                assertSoundTarget(event, element.getAsJsonObject());
            }
        }
    }

    @Test
    public void namesAndStatusIconsCoverTheCatalog() throws IOException {
        // 书、卷、卷轴物品、式名都有中英条目；每个状态增益有效果名和 18×18 的原版状态图标。
        TechniqueCatalog catalog = EvokerContent.catalog();
        catalog.getBooksList().forEach(book -> assertLanguageKey("book." + translationPath(book.getId())));
        catalog.getVolumesList().forEach(volume -> assertLanguageKey("volume." + translationPath(volume.getId())));
        for (TechniqueDefinition definition : catalog.getDefinitionsList()) {
            assertLanguageKey("technique." + translationPath(definition.getId()));
        }
        // 每卷的卷轴物品也要有中英名字；缺了英文客户端就显示目录里的中文名。
        catalog.getVolumesList().stream().filter(TechniqueScrollCatalog::hasScrollItem)
                .forEach(volume -> assertLanguageKey("item." + translationPath(volume.getId()) + "_scroll"));
        Set<String> statuses = statusIds(catalog);
        assertFalse(statuses.isEmpty());
        for (String status : statuses) {
            assertLanguageKey("effect." + translationPath(status));
            Path icon = resource(ASSETS + "textures/mob_effect/" + status.substring(PREFIX.length()) + ".png");
            BufferedImage image = ImageIO.read(icon.toFile());
            assertNotNull(icon.toString(), image);
            assertEquals(ICON_PIXELS, image.getWidth());
            assertEquals(ICON_PIXELS, image.getHeight());
        }
    }

    @Test
    public void scrollNotesAndStatusSlotLabelsCoverTheCatalog() throws IOException {
        // 卷轴提示每式补一句 .note；效果提示每条组织修正的槽位都有部位名，提示里不露语言键。
        TechniqueCatalog catalog = EvokerContent.catalog();
        for (TechniqueDefinition definition : catalog.getDefinitionsList()) {
            assertLanguageKey("technique." + translationPath(definition.getId()) + ".note");
            definition.getEffectsList().stream().filter(TechniqueEffect::hasStatusBenefit)
                    .map(TechniqueEffect::getStatusBenefit)
                    .forEach(benefit -> benefit.getTissue().getModifiersList().forEach(modifier ->
                            assertLanguageKey("effect." + translationPath(benefit.getId()) + "." + modifier.getSlotId())));
        }
    }

    @Test
    public void scrollsBackgroundsAndTechniqueIconsCoverTheCatalog() throws IOException {
        // 每卷有 32×32 卷轴物品图和 1536×1024 阅读背景；每式的 icon_id 指向本仓同名图标，带 32 和 64 两档。
        TechniqueCatalog catalog = EvokerContent.catalog();
        for (var volume : catalog.getVolumesList()) {
            String path = volume.getId().substring(PREFIX.length());
            assertImage(ASSETS + "textures/item/" + path + "_scroll.png", SCROLL_PIXELS, SCROLL_PIXELS);
            assertImage(ASSETS + "textures/gui/scroll/" + path + ".png", BACKGROUND_WIDTH, BACKGROUND_HEIGHT);
        }
        for (TechniqueDefinition definition : catalog.getDefinitionsList()) {
            String icon = definition.getPresentation().getIconId();
            assertEquals(definition.getId(), definition.getId(), icon);
            String path = ASSETS + "textures/gui/technique/" + icon.substring(PREFIX.length());
            assertImage(path + ".png", TECHNIQUE_ICON_PIXELS, TECHNIQUE_ICON_PIXELS);
            assertImage(path + "_64.png", LARGE_TECHNIQUE_ICON_PIXELS, LARGE_TECHNIQUE_ICON_PIXELS);
        }
    }

    @Test
    public void infusionDamageTypesAreRegisteredAndTagged() throws IOException {
        // 每条附行的伤害类型在本仓注册，进本行的伤害种类标签和原版两条标签，不进原版着火、冻伤标签。
        Set<String> types = infusionDamageTypes(EvokerContent.catalog());
        assertEquals(INFUSION_KINDS.keySet(), types);
        for (String path : types) {
            String type = PREFIX + path;
            JsonObject registration = json("data/" + EvokerContent.NAMESPACE + "/damage_type/" + path + ".json");
            assertTrue(type, registration.has("message_id"));
            assertTrue(type, tagValues("meridian", "kind/" + INFUSION_KINDS.get(path)).contains(type));
            for (String tag : INFUSION_VANILLA_TAGS) {
                assertTrue(tag + " 缺少 " + type, tagValues("minecraft", tag).contains(type));
            }
            for (String tag : INFUSION_EXCLUDED_TAGS) {
                assertFalse(tag + " 含有 " + type, tagValues("minecraft", tag).contains(type));
            }
        }
    }

    @Test
    public void fabricPackageIsPureData() throws IOException {
        // 正式包没有入口、混入或 Java 源；功法目录路径与 shared 的唯一来源一致。
        JsonObject metadata = json("fabric.mod.json");
        assertFalse(metadata.has("entrypoints"));
        assertFalse(metadata.has("mixins"));
        assertEquals("data/meridian_evoker/technique_catalog.txtpb",
                metadata.getAsJsonObject("custom").get("meridian_technique:catalogs").getAsString());
        JsonObject depends = metadata.getAsJsonObject("depends");
        assertTrue(depends.has("meridian_technique"));
        assertTrue(depends.has("meridian_human_host"));
        assertTrue(depends.has("meridian_vanilla_damage"));
        try (Stream<Path> files = Files.walk(EvokerContent.fabricResources().getParent())) {
            assertTrue(files.noneMatch(path -> path.toString().endsWith(".java")));
        }
    }

    private static void assertSoundTarget(String event, JsonObject sound) {
        // 原版事件和通用音效库的事件必须写 type=event；本仓文件按 Minecraft 规则落在 sounds/<路径>.ogg。
        String name = sound.get("name").getAsString();
        if (sound.has("type")) {
            assertEquals(event, "event", sound.get("type").getAsString());
            assertTrue(event, name.startsWith("minecraft:") || name.startsWith("meridian_sounds:"));
            return;
        }
        assertTrue(event, name.startsWith(PREFIX));
        Path file = resource(ASSETS + "sounds/" + name.substring(PREFIX.length()) + ".ogg");
        assertTrue(file.toString(), Files.isRegularFile(file));
    }

    private static void assertImage(String path, int width, int height) throws IOException {
        // 贴图能被 ImageIO 解码，尺寸与约定一致。
        Path file = resource(path);
        assertTrue(file.toString(), Files.isRegularFile(file));
        BufferedImage image = ImageIO.read(file.toFile());
        assertNotNull(file.toString(), image);
        assertEquals(path, width, image.getWidth());
        assertEquals(path, height, image.getHeight());
    }

    private static void assertLanguageKey(String key) {
        // 中英两份语言文件都要有同一条目，且不是空串。
        for (String language : LANGUAGES) {
            JsonObject lang = jsonUnchecked(ASSETS + "lang/" + language + ".json");
            assertTrue(language + " 缺少 " + key, lang.has(key));
            assertFalse(language + " 空条目 " + key, lang.get(key).getAsString().isBlank());
        }
    }

    private static Set<String> soundEvents(TechniqueCatalog catalog) {
        // 收集目录里全部声音效果和附行命中声的事件路径，只允许本仓命名空间。
        var events = new TreeSet<String>();
        for (TechniqueDefinition definition : catalog.getDefinitionsList()) {
            for (TechniqueEffect effect : definition.getEffectsList()) {
                soundId(effect).ifPresent(id -> {
                    assertTrue(id, id.startsWith(PREFIX));
                    events.add(id.substring(PREFIX.length()));
                });
            }
        }
        return events;
    }

    private static Optional<String> soundId(TechniqueEffect effect) {
        // 声音效果带自己的事件；附行另带命中声，由 Damage 在目标处播。
        if (effect.hasSound()) {
            return Optional.of(effect.getSound().getSoundId());
        }
        if (effect.hasElementalInfusion() && effect.getElementalInfusion().hasHitSound()) {
            return Optional.of(effect.getElementalInfusion().getHitSound().getSoundId());
        }
        return Optional.empty();
    }

    private static Set<String> infusionDamageTypes(TechniqueCatalog catalog) {
        // 附行引用的伤害类型都在本仓命名空间，按路径收集。
        var types = new TreeSet<String>();
        catalog.getDefinitionsList().forEach(definition -> definition.getEffectsList().stream()
                .filter(TechniqueEffect::hasElementalInfusion)
                .map(TechniqueEffect::getElementalInfusion)
                .map(ElementalInfusion::getDamageTypeId)
                .forEach(id -> {
                    assertTrue(id, id.startsWith(PREFIX));
                    types.add(id.substring(PREFIX.length()));
                }));
        return types;
    }

    private static Set<String> tagValues(String namespace, String tag) throws IOException {
        // 本包里的伤害类型标签；本包没有这个标签文件时为空。追加标签不能整条替换别包的内容。
        Path file = resource("data/" + namespace + "/tags/damage_type/" + tag + ".json");
        if (!Files.isRegularFile(file)) {
            return Set.of();
        }
        JsonObject json = json("data/" + namespace + "/tags/damage_type/" + tag + ".json");
        assertFalse(tag, json.has("replace") && json.get("replace").getAsBoolean());
        var values = new TreeSet<String>();
        json.getAsJsonArray("values").forEach(value -> values.add(value.getAsString()));
        return values;
    }

    private static Set<String> statusIds(TechniqueCatalog catalog) {
        // 状态增益 ID 决定原版效果注册名、语言键和图标路径。
        var ids = new TreeSet<String>();
        catalog.getDefinitionsList().forEach(definition -> definition.getEffectsList().stream()
                .filter(TechniqueEffect::hasStatusBenefit)
                .forEach(effect -> ids.add(effect.getStatusBenefit().getId())));
        return ids;
    }

    private static String translationPath(String id) {
        // 语言键把 namespace:path 写成 namespace.path。
        return id.replace(':', '.');
    }

    private static JsonObject json(String path) throws IOException {
        // 资源按 UTF-8 读取并解析为对象。
        return JsonParser.parseString(Files.readString(resource(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static JsonObject jsonUnchecked(String path) {
        // 断言辅助里不便声明受检异常，读取失败直接转为测试失败。
        try {
            return json(path);
        } catch (IOException exception) {
            throw new AssertionError(path, exception);
        }
    }

    private static Path resource(String path) {
        // fabric 资源根目录下的相对路径。
        return EvokerContent.fabricResources().resolve(path);
    }
}
