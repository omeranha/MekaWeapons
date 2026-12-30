package meranha.mekaweapons.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class BeamRenderer {
	private static final float SIZE = 0.004F;

	public static void renderBeam(VertexConsumer builder, Vec3 camPos, BeamData beam) {
		Vec3 diff = beam.end().subtract(beam.start());
		float halfLength = (float) diff.length() / 2F;
		if (halfLength < 0.0001F) {
			return;
		}

		Vec3 dir = diff.normalize();
		Vec3 center = beam.start().add(beam.end()).scale(0.5);
		Vec3 toCamera = center.subtract(camPos).normalize();
		Vec3 right = dir.cross(toCamera);
		if (right.lengthSqr() < 1E-6) {
			right = new Vec3(1, 0, 0);
		} else {
			right = right.normalize();
		}

		Vec3 up = dir.cross(right).normalize();
		right = right.scale(SIZE);
		up = up.scale(SIZE);
		float cx = (float) (center.x - camPos.x);
		float cy = (float) (center.y - camPos.y);
		float cz = (float) (center.z - camPos.z);
		draw(builder, buildBeam(cx, cy, cz, dir, right, halfLength), beam);
		draw(builder, buildBeam(cx, cy, cz, dir, up, halfLength), beam);
	}

	private static Vector3f[] buildBeam(float x, float y, float z, Vec3 dir, Vec3 offset, float halfLength) {
		return new Vector3f[] {
				new Vector3f((float) (x - offset.x - dir.x * halfLength), (float) (y - offset.y - dir.y * halfLength), (float) (z - offset.z - dir.z * halfLength)),
				new Vector3f((float) (x - offset.x + dir.x * halfLength), (float) (y - offset.y + dir.y * halfLength), (float) (z - offset.z + dir.z * halfLength)),
				new Vector3f((float) (x + offset.x + dir.x * halfLength), (float) (y + offset.y + dir.y * halfLength), (float) (z + offset.z + dir.z * halfLength)),
				new Vector3f((float) (x + offset.x - dir.x * halfLength), (float) (y + offset.y - dir.y * halfLength), (float) (z + offset.z - dir.z * halfLength))
		};
	}

	private static void draw(VertexConsumer builder, Vector3f[] quad, BeamData beam) {
		vertex(builder, quad[0], beam);
		vertex(builder, quad[1], beam);
		vertex(builder, quad[2], beam);
		vertex(builder, quad[3], beam);
		vertex(builder, quad[1], beam);
		vertex(builder, quad[0], beam);
		vertex(builder, quad[3], beam);
		vertex(builder, quad[2], beam);
	}

	private static void vertex(VertexConsumer builder, Vector3f pos, BeamData beam) {
		builder.addVertex(pos.x(), pos.y(), pos.z()).setColor(beam.r(), beam.g(), beam.b(), beam.a()).setUv(0, 0).setLight(LightCoordsUtil.FULL_BRIGHT);
	}
}
