import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import slimeknights.tconstruct.library.client.data.material.AbstractMaterialSpriteProvider.MaterialSpriteInfo;
import slimeknights.tconstruct.library.client.data.material.AbstractPartSpriteProvider.PartSpriteInfo;
import slimeknights.tconstruct.library.client.data.material.MaterialPartTextureGenerator;
import slimeknights.tconstruct.library.client.data.spritetransformer.*;
import slimeknights.tconstruct.library.client.data.util.AbstractSpriteReader;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;

/** Runs Tinkers' own palette transformers for only the three gun mount parts. */
public class GunMountMaterialAssets {
    private static final Path ROOT = Path.of("src/main/resources");
    private static final Map<ResourceLocation, JsonObject> MATERIALS = new LinkedHashMap<>();
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        try { Bootstrap.bootStrap(); }
        catch (ExceptionInInitializerError error) {
            Throwable cause = error;
            while (cause.getCause() != null) cause = cause.getCause();
            if (!(cause instanceof NoSuchMethodException) || !cause.getMessage().contains("net.minecraftforge.network.NetworkEvent.<init>")) throw error;
        }
        ISpriteTransformer.SERIALIZER.registerDeserializer(RecolorSpriteTransformer.NAME, RecolorSpriteTransformer.DESERIALIZER);
        ISpriteTransformer.SERIALIZER.registerDeserializer(OffsettingSpriteTransformer.NAME, OffsettingSpriteTransformer.DESERIALIZER);
        ISpriteTransformer.SERIALIZER.registerDeserializer(FramesSpriteTransformer.NAME, FramesSpriteTransformer.DESERIALIZER);
        IColorMapping.SERIALIZER.registerDeserializer(GreyToColorMapping.NAME, GreyToColorMapping.DESERIALIZER);
        GreyToSpriteTransformer.init();
        Gson gson = new GsonBuilder().registerTypeHierarchyAdapter(ISpriteTransformer.class, ISpriteTransformer.SERIALIZER)
                .registerTypeHierarchyAdapter(IColorMapping.class, IColorMapping.SERIALIZER).create();
        var nativeJar = Path.of(MaterialPartTextureGenerator.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        try (JarFile jar = new JarFile(nativeJar.toFile())) {
            String prefix = "assets/tconstruct/tinkering/materials/";
            for (var entry : Collections.list(jar.entries())) {
                if (!entry.getName().startsWith(prefix) || !entry.getName().endsWith(".json")) continue;
                try (var input = jar.getInputStream(entry)) {
                    String name = entry.getName().substring(prefix.length(), entry.getName().length() - 5);
                    MATERIALS.put(new ResourceLocation("tconstruct", name), JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject());
                }
            }
        }
        try (var paths = Files.walk(ROOT.resolve("assets/miztinker/tinkering/materials"))) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".json")).toList()) {
                String name = ROOT.resolve("assets/miztinker/tinkering/materials").relativize(path).toString().replace('\\', '/');
                MATERIALS.put(new ResourceLocation("miztinker", name.substring(0, name.length() - 5)), JsonParser.parseString(Files.readString(path)).getAsJsonObject());
            }
        }
        Reader reader = new Reader();
        var readerField = GreyToSpriteTransformer.class.getDeclaredField("READER");
        readerField.setAccessible(true); readerField.set(null, reader);
        List<String> outputs = new ArrayList<>();
        int generatedMaterials = 0;
        try {
            for (var entry : MATERIALS.entrySet()) {
                JsonObject render = entry.getValue(), generator = render.getAsJsonObject("generator");
                if (generator == null || !generator.has("transformer")) continue;
                var transformer = gson.fromJson(generator.get("transformer"), ISpriteTransformer.class);
                Set<MaterialStatsId> supported = new HashSet<>();
                JsonArray stats = generator.has("supported_stats") ? generator.getAsJsonArray("supported_stats") : generator.getAsJsonArray("supportedStats");
                if (stats != null) stats.forEach(s -> supported.add(new MaterialStatsId(s.getAsString())));
                boolean ignoreStats = generator.has("ignoreMaterialStats") && generator.get("ignoreMaterialStats").getAsBoolean()
                        || generator.has("ignore_material_stats") && generator.get("ignore_material_stats").getAsBoolean();
                String[] fallbacks = render.has("fallbacks") ? gson.fromJson(render.get("fallbacks"), String[].class) : new String[0];
                ResourceLocation texture = render.has("texture") ? new ResourceLocation(render.get("texture").getAsString()) : entry.getKey();
                var material = new MaterialSpriteInfo(texture, fallbacks, transformer, supported, false);
                boolean generated = false;
                for (String name : List.of("left_leg", "right_leg", "top")) {
                    var stat = new MaterialStatsId("tconstruct", name.equals("top") ? "limb" : "handle");
                    // Generate all known palettes; gun stats are supplied dynamically by Tinkers Guns.
                    var part = new PartSpriteInfo(new ResourceLocation("miztinker", "tcon_gun/tinker_gun_mount/" + name), Set.of(stat), false, false);
                    ResourceLocation output = MaterialPartTextureGenerator.outputPath(part, material);
                    MaterialPartTextureGenerator.generateSprite(reader, material, part, output, (location, image) -> {
                        try {
                            Path target = ROOT.resolve("assets/" + location.getNamespace() + "/textures/" + location.getPath() + ".png");
                            Files.createDirectories(target.getParent());
                            var base = reader.read(part.getPath());
                            if (image.getWidth() != 16 || image.getHeight() != 16) throw new AssertionError("Unexpected gun mount texture size");
                            for (int y=0;y<16;y++) for (int x=0;x<16;x++) {
                                if ((base.getPixelRGBA(x,y) >>> 24) == 0 && (image.getPixelRGBA(x,y) >>> 24) != 0) throw new AssertionError("Material spills outside gun mount mask");
                            }
                            image.writeToFile(target); outputs.add(target.toString());
                        } catch (IOException error) { throw new UncheckedIOException(error); }
                    }, (location, metadata) -> { throw new AssertionError("Unexpected animated output"); });
                    generated = true;
                }
                if (generated) generatedMaterials++;
            }
        } finally { reader.closeAll(); readerField.set(null, null); }
        Path report = Path.of("build/reports/tcon_gun"); Files.createDirectories(report);
        Files.write(report.resolve("material-textures.txt"), outputs);
        if (outputs.size() < 100) throw new AssertionError("Incomplete material coverage: " + outputs.size());
        System.out.println("Gun mount material textures: " + outputs.size() + " images, " + generatedMaterials + " material palettes; native 16x16 masks validated");
    }
    private static final class Reader extends AbstractSpriteReader {
        private String path(ResourceLocation id) { return "assets/" + id.getNamespace() + "/textures/" + id.getPath() + ".png"; }
        public boolean exists(ResourceLocation id) { return Files.isRegularFile(ROOT.resolve(path(id))) || getClass().getClassLoader().getResource(path(id)) != null; }
        public boolean metadataExists(ResourceLocation id) { return false; }
        public NativeImage read(ResourceLocation id) throws IOException {
            Path local = ROOT.resolve(path(id));
            try (InputStream input = Files.isRegularFile(local) ? Files.newInputStream(local) : getClass().getClassLoader().getResourceAsStream(path(id))) {
                if (input == null) throw new IOException("Missing texture: " + id);
                var image = NativeImage.read(input); track(image); return image;
            }
        }
        public JsonObject readMetadata(ResourceLocation id) throws IOException { throw new IOException("No animation: " + id); }
    }
}
