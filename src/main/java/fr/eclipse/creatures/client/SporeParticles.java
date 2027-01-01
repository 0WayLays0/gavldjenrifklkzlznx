package fr.eclipse.creatures.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.eclipse.creatures.entity.Mycelien;
import fr.eclipse.creatures.entity.SporeCloud;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;

/**
 * What the Mycelians give off. Taken over from the merged addon to be drawn again (tools/mycelian_assets.py): grains one can tell apart, that turn in the air as they rise,
 * and puffs that swell, tear and come apart in their spores, in place of a speckled haze.
 */
public final class SporeParticles {
   public static final int GLOW = 8843972;
   public static final int OCHRE = 13214298;
   public static final int OLIVE = 10921560;
   public static final int PALE = 14471136;
   public static final int RED = 14710856;
   public static final int LACE = 15327160;
   public static final int MOON = 12165872;

   private SporeParticles() {
   }

   private static void add(Particle var0) {
      Minecraft.getInstance().particleEngine.add(var0);
   }

   public static void spore(Level var0, Vec3 var1, Vec3 var2, int var3, float var4, int var5, boolean var6) {
      add(new SporeParticles.Mote((ClientLevel)var0, var1, var2, var3, var4, var5, var6 ? 4 : 0, var6));
   }

   public static void tuft(Level var0, Vec3 var1, Vec3 var2, int var3, float var4, int var5) {
      add(new SporeParticles.Mote((ClientLevel)var0, var1, var2, var3, var4, var5, 8, false));
   }

   public static void puff(Level var0, Vec3 var1, Vec3 var2, int var3, float var4, int var5) {
      add(new SporeParticles.Puff((ClientLevel)var0, var1, var2, var3, var4, var5));
   }

   public static void sprout(Level var0, Vec3 var1, int var2, int var3, float var4, int var5) {
      add(new SporeParticles.Sprout((ClientLevel)var0, var1, var2, var3, var4, var5));
   }

   public static void thread(Mycelien var0, Mycelien var1) {
      add(new SporeParticles.Thread((ClientLevel)var0.level(), var0, var1));
   }

   public static void cloud(SporeCloud var0) {
      if (CreatureParticles.close(var0.position())) {
         Level var1 = var0.level();
         RandomSource var2 = var0.level().random;
         int var3 = var0.tickCount;
         int var4 = var0.life() - var3;
         float var5 = var0.radius();
         float var6 = Math.max(0.35F, CreatureParticles.amount());
         if (var3 == 1) {
            add(new SporeParticles.Mould((ClientLevel)var1, var0));

            for (int var7 = 0; var7 < 5.0F * var5 * var6; var7++) {
               Vec3 var8 = Vec3.directionFromRotation(0.0F, var7 * 137.5F);
               puff(
                  var1,
                  var0.position().add(var8.x * var5 * 0.2, 0.4 + var2.nextFloat() * var5 * 0.4, var8.z * var5 * 0.2),
                  new Vec3(var8.x, 0.0, var8.z).scale(var5 * (0.05 + var2.nextFloat() * 0.06)),
                  26 + var2.nextInt(16),
                  0.7F + var5 * 0.18F,
                  var2.nextBoolean() ? 10921560 : 13214298
               );
            }
         }

         if (var4 >= 14) {
            float var10 = var0.reach(0.0F);
            if (var2.nextFloat() < var5 * 0.2F * var6) {
               Vec3 var11 = around(var0, var2, var10, 0.25 + var2.nextFloat() * 1.1);
               puff(
                  var1,
                  var11,
                  new Vec3(var2.nextGaussian() * 0.01, 0.006, var2.nextGaussian() * 0.01),
                  24 + var2.nextInt(14),
                  0.7F + var2.nextFloat() * 0.5F,
                  var2.nextInt(3) == 0 ? 10921560 : 13214298
               );
            }

            for (float var12 = var5 * 0.45F * var6; var2.nextFloat() < var12; var12--) {
               boolean var9 = var2.nextInt(4) == 0;
               spore(
                  var1,
                  around(var0, var2, var10, 0.1 + var2.nextFloat() * 1.5),
                  new Vec3(var2.nextGaussian() * 0.012, 0.012, var2.nextGaussian() * 0.012),
                  26 + var2.nextInt(24),
                  var9 ? 0.11F : 0.075F,
                  var9 ? 8843972 : 13214298,
                  var9
               );
            }
         }
      }
   }

   private static Vec3 around(SporeCloud var0, RandomSource var1, float var2, double var3) {
      float var5 = var1.nextFloat() * (float) (Math.PI * 2);
      float var6 = Mth.sqrt(var1.nextFloat()) * var2;
      return var0.position().add(Mth.cos(var5) * var6, var3, Mth.sin(var5) * var6);
   }

   private static int lightAt(ClientLevel var0, double var1, double var3, double var5) {
      BlockPos var7 = BlockPos.containing(var1, var3, var5);
      int var8 = LevelRenderer.getLightColor(var0, var7);
      int var9 = LevelRenderer.getLightColor(var0, var7.above());
      return LightTexture.pack(Math.max(LightTexture.block(var8), LightTexture.block(var9)), Math.max(LightTexture.sky(var8), LightTexture.sky(var9)));
   }

   private static final class Mote extends SingleQuadParticle {
      private final float full;
      private final float phase;
      private final int look;
      private final boolean lit;

      private Mote(ClientLevel var1, Vec3 var2, Vec3 var3, int var4, float var5, int var6, int var7, boolean var8) {
         super(var1, var2.x, var2.y, var2.z);
         this.setSize(0.06F, 0.06F);
         this.setPos(var2.x, var2.y, var2.z);
         this.xd = var3.x;
         this.yd = var3.y;
         this.zd = var3.z;
         this.friction = 0.9F;
         this.gravity = var7 == 8 ? 0.012F : 0.006F;
         this.lifetime = var4;
         this.full = var5 * 1.7F;
         this.lit = var8;
         this.look = var7 + this.random.nextInt(4);
         this.phase = this.random.nextFloat() * (float) (Math.PI * 2);
         this.setColor((var6 >> 16 & 0xFF) / 255.0F, (var6 >> 8 & 0xFF) / 255.0F, (var6 & 0xFF) / 255.0F);
      }

      public void tick() {
         float var1 = (float)(this.level.getGameTime() % 24000L) * 0.05F;
         float turn = this.age * 0.17F + this.phase;
         this.xd = this.xd + Mth.cos(turn) * 0.0030;
         this.zd = this.zd + Mth.sin(turn) * 0.0030;
         this.yd = this.yd + Mth.sin((float)(this.x + this.z) * 0.9F + var1 * 1.3F) * 0.0011;
         super.tick();
         if (this.onGround) {
            this.xd = this.zd = 0.0;
         }
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         if (!ShaderPacks.later(this)) {
            float var4 = Math.min(1.0F, (this.age + var3) / this.lifetime);
            this.alpha = Math.min(1.0F, var4 * 8.0F)
               * Math.min(1.0F, (1.0F - var4) * 4.0F)
               * (this.lit ? 0.7F + 0.3F * Mth.sin((this.age + var3) * 0.35F + this.phase) : 0.95F);
            this.oRoll = this.roll = this.look >= 8 ? Mth.sin((this.age + var3) * 0.16F + this.phase) * 0.35F : 0.0F;
            if (this.alpha > 0.03F) {
               super.render(var1, var2, var3);
            }
         }
      }

      public float getQuadSize(float var1) {
         return this.full * (this.lit ? 1.0F + 0.18F * Mth.sin((this.age + var1) * 0.35F + this.phase) : 1.0F);
      }

      protected int getLightColor(float var1) {
         return this.lit ? 15728880 : SporeParticles.lightAt(this.level, this.x, this.y, this.z);
      }

      protected float getU0() {
         return this.look / 16.0F;
      }

      protected float getU1() {
         return (this.look + 1) / 16.0F;
      }

      protected float getV0() {
         return CreatureParticles.Art.SPORES.v(0.0F);
      }

      protected float getV1() {
         return CreatureParticles.Art.SPORES.v(1.0F);
      }

      public ParticleRenderType getRenderType() {
         return CreatureParticles.SHEET;
      }
   }

   private static final class Mould extends CreatureParticles.Shaped {
      private static final float STEP = 0.5F;
      private final SporeCloud cloud;
      private final List<SporeParticles.Mould.Tile> tiles = new ArrayList<>();
      private final float half;
      private final float look;

      private Mould(ClientLevel var1, SporeCloud var2) {
         super(var1, null, var2.position(), CreatureParticles.Art.MOULD, var2.life() + 12);
         this.cloud = var2;
         this.half = Mth.ceil(var2.radius() / 0.5F) * 0.5F;
         this.look = var2.getId() % 2 * 0.5F;
         Vec3 var3 = var2.position();

         for (float var4 = -this.half; var4 < this.half; var4 += 0.5F) {
            for (float var5 = -this.half; var5 < this.half; var5 += 0.5F) {
               float var6 = var4 + 0.25F;
               float var7 = var5 + 0.25F;
               if (!(var6 * var6 + var7 * var7 > this.half * this.half)) {
                  Vec3 var8 = var3.add(var6, 1.05, var7);
                  BlockHitResult var9 = var1.clip(new ClipContext(var8, var8.add(0.0, -2.6, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, var2));
                  if (var9.getType() == HitResult.Type.BLOCK && !var9.isInside() && var1.getFluidState(var9.getBlockPos()).isEmpty()) {
                     this.tiles
                        .add(
                           new SporeParticles.Mould.Tile(
                              var4,
                              var5,
                              (float)(var9.getLocation().y - var3.y),
                              LevelRenderer.getLightColor(var1, BlockPos.containing(var9.getLocation().add(0.0, 0.1, 0.0)))
                           )
                        );
                  }
               }
            }
         }
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         if (!this.tiles.isEmpty() && !ShaderPacks.later(this)) {
            this.out = var1;
            Vec3 var4 = var2.getPosition();
            float var5 = this.age + var3;
            float var6 = this.half * 1.15F * Math.min(1.0F, 1.0F - (float)Math.pow(1.0F - Math.min(1.0F, var5 / 24.0F), 2.0));
            float var7 = (float)(this.x - var4.x);
            float var8 = (float)(this.y - var4.y);
            float var9 = (float)(this.z - var4.z);
            float var10 = 0.012F + this.cloud.getId() % 5 * 0.003F + (float)var4.distanceTo(new Vec3(this.x, this.y, this.z)) * 8.0E-4F;
            this.color = tint(16777215, 0.92F * Mth.clamp((this.lifetime - var5) / 22.0F, 0.0F, 1.0F));

            for (SporeParticles.Mould.Tile var12 : this.tiles) {
               this.light = var12.light;

               for (int var13 = 0; var13 < 4; var13++) {
                  float var14 = var12.x + (var13 < 2 ? 0.0F : 0.5F);
                  float var15 = var12.z + (var13 != 1 && var13 != 2 ? 0.0F : 0.5F);
                  this.veil = Mth.clamp((var6 - Mth.sqrt(var14 * var14 + var15 * var15)) / 0.5F, 0.0F, 1.0F);
                  this.corner(
                     var7 + var14,
                     var8 + var12.y + var10,
                     var9 + var15,
                     this.look + (var14 + this.half) / (2.0F * this.half) * 0.498F + 0.001F,
                     (var15 + this.half) / (2.0F * this.half) * 0.996F + 0.002F
                  );
               }
            }

            this.veil = 1.0F;
         }
      }

      public AABB getRenderBoundingBox(float var1) {
         return AABB.ofSize(this.cloud.position(), this.half * 2.0F, 3.0, this.half * 2.0F);
      }

      private record Tile(float x, float z, float y, int light) {
      }
   }

   private static final class Puff extends SingleQuadParticle {
      private final float full;
      private final boolean flip;
      private boolean torn;

      private Puff(ClientLevel var1, Vec3 var2, Vec3 var3, int var4, float var5, int var6) {
         super(var1, var2.x, var2.y, var2.z);
         this.setSize(0.3F, 0.2F);
         this.setPos(var2.x, var2.y, var2.z);
         this.xd = var3.x;
         this.yd = var3.y;
         this.zd = var3.z;
         this.friction = 0.86F;
         this.lifetime = var4;
         this.full = var5;
         this.flip = this.random.nextBoolean();
         this.setColor((var6 >> 16 & 0xFF) / 255.0F, (var6 >> 8 & 0xFF) / 255.0F, (var6 & 0xFF) / 255.0F);
      }

      /** Which of its four pictures: whole, swollen, torn, specks. */
      private int look() {
         float var1 = (float)this.age / this.lifetime;
         return var1 < 0.16F ? 0 : (var1 < 0.5F ? 1 : (var1 < 0.78F ? 2 : 3));
      }

      public void tick() {
         super.tick();
         this.yd += 0.0012;
         if (!this.torn && this.look() >= 2) {
            // It comes apart in its spores
            this.torn = true;
            int var1 = (this.bCol * 255.0F > 0 ? (int)(this.rCol * 255.0F) << 16 | (int)(this.gCol * 255.0F) << 8 | (int)(this.bCol * 255.0F) : 13214298);

            for (int var2 = 0; var2 < 2; var2++) {
               SporeParticles.spore(
                  this.level,
                  new Vec3(this.x + this.random.nextGaussian() * this.full * 0.35, this.y + this.random.nextGaussian() * this.full * 0.25, this.z + this.random.nextGaussian() * this.full * 0.35),
                  new Vec3(this.xd * 0.5, 0.012, this.zd * 0.5),
                  22 + this.random.nextInt(16),
                  0.075F,
                  var2 == 0 ? 8843972 : var1,
                  var2 == 0
               );
            }
         }
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         if (!ShaderPacks.later(this)) {
            float var4 = Math.min(1.0F, (this.age + var3) / this.lifetime);
            this.alpha = 0.95F * Math.min(1.0F, (1.0F - var4) * 5.0F)
               * (float)Mth.clamp((var2.getPosition().distanceTo(new Vec3(this.x, this.y, this.z)) - 0.8) / 1.6, 0.0, 1.0);
            if (this.alpha > 0.03F) {
               super.render(var1, var2, var3);
            }
         }
      }

      public float getQuadSize(float var1) {
         float var2 = Math.min(1.0F, (this.age + var1) / this.lifetime);
         return this.full * 0.82F * (0.55F + 0.45F * (1.0F - (1.0F - var2) * (1.0F - var2)));
      }

      protected int getLightColor(float var1) {
         return SporeParticles.lightAt(this.level, this.x, this.y, this.z);
      }

      protected float getU0() {
         return (this.look() + (this.flip ? 1 : 0)) / 4.0F;
      }

      protected float getU1() {
         return (this.look() + (this.flip ? 0 : 1)) / 4.0F;
      }

      protected float getV0() {
         return CreatureParticles.Art.CLOUDS.v(0.0F);
      }

      protected float getV1() {
         return CreatureParticles.Art.CLOUDS.v(1.0F);
      }

      public ParticleRenderType getRenderType() {
         return CreatureParticles.SHEET;
      }
   }

   private static final class Sprout extends CreatureParticles.Shaped {
      private final int delay;
      private final int look;
      private final float size;
      private final float turn;
      private boolean out_;

      private Sprout(ClientLevel var1, Vec3 var2, int var3, int var4, float var5, int var6) {
         super(var1, null, var2, CreatureParticles.Art.SPROUTS, var3 + var4);
         this.delay = var3;
         this.size = var5;
         this.look = var6 + (this.random.nextBoolean() ? 4 : 0);
         this.turn = this.random.nextFloat() * (float) Math.PI;
      }

      @Override
      public void tick() {
         super.tick();
         if (this.age >= this.lifetime - 3 && !this.out_) {
            this.out_ = true;
            Vec3 var1 = new Vec3(this.x, this.y + this.size * 0.8, this.z);

            for (int var2 = 0; var2 < 3; var2++) {
               SporeParticles.spore(
                  this.level,
                  var1,
                  new Vec3(this.random.nextGaussian() * 0.04, 0.04 + this.random.nextFloat() * 0.04, this.random.nextGaussian() * 0.04),
                  20 + this.random.nextInt(14),
                  0.08F,
                  var2 == 0 ? 8843972 : 13214298,
                  var2 == 0
               );
            }
         }
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         float var4 = this.age + var3 - this.delay;
         if (!(var4 <= 0.0F) && !ShaderPacks.later(this)) {
            this.out = var1;
            Vec3 var5 = var2.getPosition();
            float var6 = Math.min(1.0F, var4 / 5.0F) - 1.0F;
            float var7 = 1.0F + 2.70158F * var6 * var6 * var6 + 1.70158F * var6 * var6;
            float var8 = Mth.clamp((this.lifetime - this.age - var3) / 3.0F, 0.0F, 1.0F);
            float var9 = this.size * var7 * (0.35F + 0.65F * var8);
            float var10 = this.size * 0.5F * (0.6F + 0.4F * var7) * (1.35F - 0.35F * var8);
            this.light = SporeParticles.lightAt(this.level, this.x, this.y + 0.1, this.z);
            this.color = tint(16777215, Math.min(1.0F, var8 * 1.5F));
            float var11 = (float)(this.x - var5.x);
            float var12 = (float)(this.y - var5.y);
            float var13 = (float)(this.z - var5.z);
            float var14 = Mth.sin(var4 * 0.5F + this.turn) * 0.04F * this.size;

            for (int var15 = 0; var15 < 2; var15++) {
               float var16 = Mth.cos(this.turn + var15 * (float) (Math.PI / 2)) * var10;
               float var17 = Mth.sin(this.turn + var15 * (float) (Math.PI / 2)) * var10;
               float var18 = this.look / 8.0F;
               float var19 = (this.look + 1) / 8.0F;
               this.corner(var11 - var16 + var14, var12 + var9, var13 - var17, var18, 0.0F);
               this.corner(var11 - var16, var12, var13 - var17, var18, 1.0F);
               this.corner(var11 + var16, var12, var13 + var17, var19, 1.0F);
               this.corner(var11 + var16 + var14, var12 + var9, var13 + var17, var19, 0.0F);
            }
         }
      }
   }

   private static final class Thread extends CreatureParticles.Shaped {
      private static final int KNOTS = 11;
      private static final float GROW = 9.0F;
      private static final float WITHER = 7.0F;
      private final Mycelien from;
      private final Mycelien to;
      private final Vec3[] path = new Vec3[11];
      private final float phase;
      private Vec3 a;
      private Vec3 b;
      private int broken = -1;

      private Thread(ClientLevel var1, Mycelien var2, Mycelien var3) {
         super(var1, var2, var2.position(), CreatureParticles.Art.WEB, Integer.MAX_VALUE);
         this.from = var2;
         this.to = var3;
         this.phase = this.random.nextFloat();
      }

      @Override
      public void tick() {
         this.age++;
         if (this.broken < 0 && (this.from.isRemoved() || this.from.linked() != this.to || !this.from.fx().threadTo(this.to))) {
            this.broken = this.age;
         }

         if (this.broken >= 0 && this.age > this.broken + 7.0F) {
            this.remove();
         }

         this.setPos(this.from.getX(), this.from.getY() + 1.0, this.from.getZ());
      }

      private static Vec3 heart(Mycelien var0, float var1) {
         return var0.getPosition(var1).add(0.0, var0.kind().heart, 0.0);
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         if (!ShaderPacks.later(this)) {
            this.out = var1;
            if (this.broken < 0 || this.a == null) {
               this.a = heart(this.from, var3);
               this.b = heart(this.to, var3);
            }

            Vec3 var4 = var2.getPosition();
            float var5 = this.age + var3;
            float var6 = (float)this.a.distanceTo(this.b);
            float var7 = Math.min(1.0F, var5 / 9.0F);
            float var8 = this.broken < 0 ? 1.0F : 1.0F - Mth.clamp((var5 - this.broken) / 7.0F, 0.0F, 1.0F);
            float var9 = Mth.clamp(1.3F - var6 * 0.1F, 0.35F, 1.0F) * Mth.clamp(var6 * 0.35F, 0.1F, 1.1F);
            float var10 = (float)Math.min(this.from.getY(), this.to.getY()) + 0.06F;

            for (int var11 = 0; var11 < 11; var11++) {
               float var12 = var11 / 10.0F * var7;
               float var13 = 4.0F * var12 * (1.0F - var12);
               float var14 = Mth.sin(var5 * 0.07F + var11 * 0.8F + this.phase * 6.0F) * 0.05F * var13;
               Vec3 var15 = this.a.lerp(this.b, var12).add(var14, -var9 * var13 - (1.0F - var8) * var13 * 0.8, var14 * 0.7);
               this.path[var11] = new Vec3(var15.x, Math.max(var15.y, (double)var10), var15.z).subtract(var4);
            }

            this.light = SporeParticles.lightAt(this.level, (this.a.x + this.b.x) / 2.0, (this.a.y + this.b.y) / 2.0, (this.a.z + this.b.z) / 2.0);
            this.color = tint(16777215, 0.95F * var8);
            this.ribbon(0.075F, 0.0F, var6, -1.0F);
            this.light = 15728880;
            this.color = tint(8843972, 0.9F * var8);
            this.ribbon(0.12F, 0.5F, var6, Mth.frac(var5 * 0.022F + this.phase) * 1.4F - 0.2F);
         }
      }

      private void ribbon(float var1, float var2, float var3, float var4) {
         for (int var5 = 0; var5 < 10; var5++) {
            float var6 = var5 / 10.0F;
            float var7 = (var5 + 1) / 10.0F;
            float var8 = glow(var6, var4);
            float var9 = glow(var7, var4);
            if (!(var8 + var9 < 0.02F)) {
               Vec3 var10 = this.path[var5];
               Vec3 var11 = this.path[var5 + 1];
               Vec3 var12 = this.side(var5);
               Vec3 var13 = this.side(var5 + 1);
               float var14 = var6 * Math.min(1.0F, var3 / 9.0F);
               float var15 = var7 * Math.min(1.0F, var3 / 9.0F);
               this.veil = var8;
               this.corner((float)(var10.x + var12.x * var1), (float)(var10.y + var12.y * var1), (float)(var10.z + var12.z * var1), var14, var2 + 0.02F);
               this.corner((float)(var10.x - var12.x * var1), (float)(var10.y - var12.y * var1), (float)(var10.z - var12.z * var1), var14, var2 + 0.48F);
               this.veil = var9;
               this.corner((float)(var11.x - var13.x * var1), (float)(var11.y - var13.y * var1), (float)(var11.z - var13.z * var1), var15, var2 + 0.48F);
               this.corner((float)(var11.x + var13.x * var1), (float)(var11.y + var13.y * var1), (float)(var11.z + var13.z * var1), var15, var2 + 0.02F);
            }
         }

         this.veil = 1.0F;
      }

      private static float glow(float var0, float var1) {
         return var1 < -0.5F ? 1.0F : 0.16F + 0.84F * (float)Math.exp(-Mth.square((var0 - var1) / 0.13F));
      }

      private Vec3 side(int var1) {
         Vec3 var2 = this.path[Math.min(10, var1 + 1)].subtract(this.path[Math.max(0, var1 - 1)]);
         Vec3 var3 = var2.cross(this.path[var1]);
         return var3.lengthSqr() < 1.0E-8 ? new Vec3(0.0, 1.0, 0.0) : var3.normalize();
      }

      public AABB getRenderBoundingBox(float var1) {
         return this.from.getBoundingBox().minmax(this.to.getBoundingBox()).inflate(1.0);
      }
   }
}
