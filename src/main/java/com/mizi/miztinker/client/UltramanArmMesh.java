package com.mizi.miztinker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Two-bone skinning of the existing arm mesh, retaining skin/armor UVs and render passes. */
public final class UltramanArmMesh {
    private static final Map<ModelPart.Cube, List<Face>> MESHES = new WeakHashMap<>();
    private static final float[] JOINT_CUTS = {2, 3, 4, 5, 6};

    private record Vertex(float x, float y, float z, float u, float v) {
        Vertex interpolate(Vertex other, float t) {
            return new Vertex(x + (other.x - x) * t, y + (other.y - y) * t, z + (other.z - z) * t,
                    u + (other.u - u) * t, v + (other.v - v) * t);
        }
    }

    private record Face(List<Vertex> vertices, Vector3f normal) {}

    private UltramanArmMesh() {}

    public static void render(List<ModelPart.Cube> cubes, Quaternionfc elbow, PoseStack.Pose pose,
                              VertexConsumer consumer, int light, int overlay, float red, float green, float blue, float alpha) {
        for (ModelPart.Cube cube : cubes) {
            for (Face face : MESHES.computeIfAbsent(cube, UltramanArmMesh::subdivide)) {
                List<Vertex> vertices = face.vertices;
                // Cuboids produce quads. The triangle fan also supports clipped custom arm geometry.
                if (vertices.size() == 4) {
                    for (Vertex vertex : vertices) emit(vertex, face.normal, elbow, pose, consumer, light, overlay, red, green, blue, alpha);
                } else {
                    for (int i = 1; i < vertices.size() - 1; i++) {
                        emit(vertices.get(0), face.normal, elbow, pose, consumer, light, overlay, red, green, blue, alpha);
                        emit(vertices.get(i), face.normal, elbow, pose, consumer, light, overlay, red, green, blue, alpha);
                        emit(vertices.get(i + 1), face.normal, elbow, pose, consumer, light, overlay, red, green, blue, alpha);
                        emit(vertices.get(i + 1), face.normal, elbow, pose, consumer, light, overlay, red, green, blue, alpha);
                    }
                }
            }
        }
    }

    private static List<Face> subdivide(ModelPart.Cube cube) {
        List<Face> result = new ArrayList<>();
        for (ModelPart.Polygon polygon : cube.polygons) {
            List<Vertex> original = new ArrayList<>();
            for (ModelPart.Vertex v : polygon.vertices) original.add(new Vertex(v.pos.x, v.pos.y, v.pos.z, v.u, v.v));
            List<List<Vertex>> strips = new ArrayList<>();
            strips.add(original);
            for (float cut : JOINT_CUTS) {
                List<List<Vertex>> next = new ArrayList<>();
                for (List<Vertex> strip : strips) {
                    float min = Float.POSITIVE_INFINITY;
                    float max = Float.NEGATIVE_INFINITY;
                    for (Vertex v : strip) { min = Math.min(min, v.y); max = Math.max(max, v.y); }
                    if (min < cut - 0.0001F && max > cut + 0.0001F) {
                        next.add(clip(strip, cut, true));
                        next.add(clip(strip, cut, false));
                    } else next.add(strip);
                }
                strips = next;
            }
            for (List<Vertex> strip : strips) {
                if (strip.size() >= 3) result.add(new Face(List.copyOf(strip), new Vector3f(polygon.normal)));
            }
        }
        return List.copyOf(result);
    }

    private static List<Vertex> clip(List<Vertex> vertices, float cut, boolean upper) {
        List<Vertex> result = new ArrayList<>();
        Vertex previous = vertices.get(vertices.size() - 1);
        boolean previousInside = upper ? previous.y <= cut : previous.y >= cut;
        for (Vertex current : vertices) {
            boolean inside = upper ? current.y <= cut : current.y >= cut;
            if (inside != previousInside) result.add(previous.interpolate(current, (cut - previous.y) / (current.y - previous.y)));
            if (inside) result.add(current);
            previous = current;
            previousInside = inside;
        }
        return result;
    }

    public static Vector3f skinPosition(Vector3f position, Quaternionfc elbow) {
        float weight = Math.max(0, Math.min(1, (position.y - 2) / 4));
        weight = weight * weight * (3 - 2 * weight);
        Vector3f lower = new Vector3f(position).sub(0, UltramanPose.ELBOW_Y, 0).rotate(elbow).add(0, UltramanPose.ELBOW_Y, 0);
        return position.lerp(lower, weight);
    }

    private static void emit(Vertex vertex, Vector3f normal, Quaternionfc elbow, PoseStack.Pose pose,
                             VertexConsumer consumer, int light, int overlay, float red, float green, float blue, float alpha) {
        Vector3f position = skinPosition(new Vector3f(vertex.x, vertex.y, vertex.z), elbow).mul(1 / 16.0F);
        pose.pose().transformPosition(position);
        float weight = Math.max(0, Math.min(1, (vertex.y - 2) / 4));
        weight = weight * weight * (3 - 2 * weight);
        // Quaternion interpolation keeps normals finite even at a fully folded elbow.
        Vector3f transformedNormal = new Vector3f(normal).rotate(new org.joml.Quaternionf().slerp(elbow, weight));
        pose.normal().transform(transformedNormal).normalize();
        consumer.vertex(position.x, position.y, position.z, red, green, blue, alpha, vertex.u, vertex.v,
                overlay, light, transformedNormal.x, transformedNormal.y, transformedNormal.z);
    }
}
