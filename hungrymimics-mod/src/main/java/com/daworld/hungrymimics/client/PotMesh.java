package com.daworld.hungrymimics.client;

import com.daworld.hungrymimics.HungryMimics;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.booleans.BooleanArrayList;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.StringTokenizer;

/** The triangles of one kind of pot, in six parts: body, lid, lower fangs, upper fangs, throat with stew, and the two front fangs. */
final class PotMesh {
    static final int BODY = 0, LID = 1, LOWER = 2, UPPER = 3, THROAT = 4, FRONT = 5;
    private static final Map<String, PotMesh> ALL = new HashMap<>();
    /** x y z u v for each corner */
    private final float[][] parts = new float[6][]; private final boolean[][] lit = new boolean[6][];
    static void forget() { ALL.clear(); }
    static PotMesh of(String name) { return ALL.computeIfAbsent(name, PotMesh::new); }
    /** reads a plain OBJ model: one object for each part, and what glows in the dark has the material "glowing" */
    private PotMesh(String name) {
        for (int p = 0; p < parts.length; p++) { parts[p] = new float[0]; lit[p] = new boolean[0]; }
        try (var in = Minecraft.getInstance().getResourceManager().openAsReader(HungryMimics.rl("pot/" + name + ".obj"))) {
            var at = new ArrayList<float[]>(); var on = new ArrayList<float[]>(); var corners = new FloatArrayList(); var glows = new BooleanArrayList(); int part = -1; boolean glow = false;
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                var words = new StringTokenizer(line); if (!words.hasMoreTokens()) continue;
                switch (words.nextToken()) {
                    case "v" -> at.add(new float[]{next(words), next(words), next(words)});
                    case "vt" -> on.add(new float[]{next(words), 1 - next(words)});
                    case "o" -> { keep(part, corners, glows); part++; }
                    case "usemtl" -> glow = words.nextToken().equals("glowing");
                    case "f" -> { glows.add(glow); for (int c = 0; c < 3; c++) { String w = words.nextToken(); int cut = w.indexOf('/'); float[] a = at.get(Integer.parseInt(w, 0, cut, 10) - 1), t = on.get(Integer.parseInt(w, cut + 1, w.length(), 10) - 1); for (float x : a) corners.add(x); corners.add(t[0]); corners.add(t[1]); } }
                    default -> { }
                }
            }
            keep(part, corners, glows);
        } catch (IOException | RuntimeException e) { HungryMimics.LOG.error("The shape of the pot {} could not be read", name, e); }
    }
    private static float next(StringTokenizer words) { return Float.parseFloat(words.nextToken()); }
    private void keep(int part, FloatArrayList corners, BooleanArrayList glows) { if (part >= 0 && part < parts.length) { parts[part] = corners.toFloatArray(); lit[part] = glows.toBooleanArray(); } corners.clear(); glows.clear(); }
    /** light is already painted on, so every corner faces up and only the brightness of the place counts */
    void draw(int part, boolean glow, Matrix4f m, VertexConsumer out, int light, int overlay, int up, int tint) {
        float[] v = parts[part]; boolean[] l = lit[part];
        for (int i = 0, o = 0; i < l.length; i++, o += 15) { if (glow && !l[i]) continue; for (int c = 0; c < 4; c++) { int q = o + Math.min(c, 2) * 5; float x = v[q], y = v[q + 1], z = v[q + 2]; out.addVertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), m.m02() * x + m.m12() * y + m.m22() * z + m.m32(), tint, v[q + 3], v[q + 4], overlay, light, 0, up, 0); } }
    }
}
