/*
 * Copyright 2026 Yusuf Ismail
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.realyusufismail.bentenmod.core.init;

import io.github.realyusufismail.bentenmod.BenTenMod;
import io.github.realyusufismail.bentenmod.entity.PlumberEntity;
import io.github.realyusufismail.bentenmod.entity.CrabBoltEntity;
import io.github.realyusufismail.bentenmod.entity.CrabEntity;
import io.github.realyusufismail.bentenmod.entity.CrystalShardEntity;
import io.github.realyusufismail.bentenmod.entity.DiagonEntity;
import io.github.realyusufismail.bentenmod.entity.DiagonTentacleEntity;
import io.github.realyusufismail.bentenmod.entity.DittoCloneEntity;
import io.github.realyusufismail.bentenmod.entity.EsotericBoltEntity;
import io.github.realyusufismail.bentenmod.entity.EsotericaEntity;
import io.github.realyusufismail.bentenmod.entity.HeartShrineEntity;
import io.github.realyusufismail.bentenmod.entity.LucubraEntity;
import io.github.realyusufismail.bentenmod.entity.NullVoidPrisonerEntity;
import io.github.realyusufismail.bentenmod.entity.NullGuardianEntity;
import io.github.realyusufismail.bentenmod.entity.ForeverKnightEntity;
import io.github.realyusufismail.bentenmod.entity.MutantBatEntity;
import io.github.realyusufismail.bentenmod.entity.MutantFrogEntity;
import io.github.realyusufismail.bentenmod.entity.TechadonEntity;
import io.github.realyusufismail.bentenmod.entity.OmnitrixCowEntity;
import io.github.realyusufismail.bentenmod.entity.LepidopterranEntity;
import io.github.realyusufismail.bentenmod.entity.NullVoidPortalEntity;
import io.github.realyusufismail.bentenmod.entity.RiftPortalEntity;
import io.github.realyusufismail.bentenmod.entity.PlumberBoltEntity;
import io.github.realyusufismail.bentenmod.entity.PrisonWardenEntity;
import io.github.realyusufismail.bentenmod.entity.SixSixEntity;
import io.github.realyusufismail.bentenmod.entity.SixSixMissileEntity;
import io.github.realyusufismail.bentenmod.entity.SlimeSpitEntity;
import io.github.realyusufismail.bentenmod.entity.VilgaxDroneEntity;
import io.github.realyusufismail.bentenmod.entity.VilgaxEntity;
import io.github.realyusufismail.bentenmod.entity.ZsSkayrEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import io.github.realyusufismail.bentenmod.core.item.ModSpawnEggItem;
import io.github.realyusufismail.bentenmod.entity.part.HitboxPartEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketBoxes;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketMissileEntity;
import io.github.realyusufismail.bentenmod.entity.rustbucket.RustbucketPartEntity;
import io.github.realyusufismail.bentenmod.platform.registry.RegistrationProvider;
import io.github.realyusufismail.bentenmod.platform.registry.RegistryObject;


public class EntityTypesInit {
    public static final RegistrationProvider<EntityType<?>> ENTITY_TYPES =
            RegistrationProvider.get(Registries.ENTITY_TYPE, BenTenMod.MOD_ID);
    // registering the entities
    public static final RegistryObject<EntityType<CrabEntity>> CRAB_ENTITY =
            ENTITY_TYPES.register("crab", () -> createStandardEntityType("crab", CrabEntity::new,
                    MobCategory.MONSTER, 1.3f, 1.8f));
    public static final RegistryObject<EntityType<CrabBoltEntity>> CRAB_BOLT_ENTITY =
            ENTITY_TYPES.register("crab_bolt", () -> createStandardEntityType("crab_bolt",
                    CrabBoltEntity::new, MobCategory.MISC, 0.5F, 0.5F));
    public static final RegistryObject<EntityType<VilgaxEntity>> VILGAX_ENTITY =
            ENTITY_TYPES.register("vilgax",
                    () -> EntityType.Builder.of(VilgaxEntity::new, MobCategory.MONSTER)
                        .sized(1.4F, 3.4F)
                        .fireImmune()
                        .build(BenTenMod.MOD_ID + ":vilgax"));
    public static final RegistryObject<EntityType<VilgaxDroneEntity>> VILGAX_DRONE_ENTITY =
            ENTITY_TYPES.register("vilgax_drone", () -> createStandardEntityType("vilgax_drone",
                    VilgaxDroneEntity::new, MobCategory.MONSTER, 0.8F, 0.8F));
    public static final RegistryObject<EntityType<NullVoidPrisonerEntity>> NULL_VOID_PRISONER =
            ENTITY_TYPES.register("null_void_prisoner",
                    () -> createStandardEntityType("null_void_prisoner",
                            NullVoidPrisonerEntity::new, MobCategory.MONSTER, 0.8F, 2.0F));
    public static final RegistryObject<EntityType<NullGuardianEntity>> NULL_GUARDIAN =
            ENTITY_TYPES.register("null_guardian", () -> createStandardEntityType("null_guardian",
                    NullGuardianEntity::new, MobCategory.MONSTER, 2.2F, 2.0F));
    public static final RegistryObject<EntityType<LepidopterranEntity>> LEPIDOPTERAN =
            ENTITY_TYPES.register("lepidopterran", () -> createStandardEntityType("lepidopterran",
                    LepidopterranEntity::new, MobCategory.MONSTER, 1.0F, 1.2F));
    public static final RegistryObject<EntityType<PrisonWardenEntity>> PRISON_WARDEN =
            ENTITY_TYPES.register("prison_warden", () -> createStandardEntityType("prison_warden",
                    PrisonWardenEntity::new, MobCategory.MONSTER, 1.3F, 2.8F));
    public static final RegistryObject<EntityType<SlimeSpitEntity>> LEPIDOPTERAN_SLIME =
            ENTITY_TYPES.register("lepidopterran_slime",
                    () -> createStandardEntityType("lepidopterran_slime", SlimeSpitEntity::new,
                            MobCategory.MISC, 0.25F, 0.25F));
    public static final RegistryObject<EntityType<PlumberBoltEntity>> PLUMBER_BOLT =
            ENTITY_TYPES.register("plumber_bolt",
                    () -> EntityType.Builder
                        .<PlumberBoltEntity>of(PlumberBoltEntity::new, MobCategory.MISC)
                        .sized(0.2F, 0.2F)
                        .clientTrackingRange(64)
                        .updateInterval(1)
                        .build(BenTenMod.MOD_ID + ":plumber_bolt"));
    public static final RegistryObject<EntityType<NullVoidPortalEntity>> NULL_VOID_PORTAL =
            ENTITY_TYPES.register("null_void_portal",
                    () -> EntityType.Builder.of(NullVoidPortalEntity::new, MobCategory.MISC)
                        .sized(2.0F, 3.0F)
                        .clientTrackingRange(48)
                        .updateInterval(1)
                        .build(BenTenMod.MOD_ID + ":null_void_portal"));
    public static final RegistryObject<EntityType<RiftPortalEntity>> RIFT_PORTAL =
            ENTITY_TYPES.register("rift_portal",
                    () -> EntityType.Builder.of(RiftPortalEntity::new, MobCategory.MISC)
                        .sized(2.0F, 3.0F)
                        .fireImmune()
                        .clientTrackingRange(10)
                        .build(BenTenMod.MOD_ID + ":rift_portal"));
    public static final RegistryObject<EntityType<ZsSkayrEntity>> ZS_SKAYR_ENTITY =
            ENTITY_TYPES.register("zs_skayr", () -> createStandardEntityType("zs_skayr",
                    ZsSkayrEntity::new, MobCategory.MONSTER, 1.2F, 3.0F));
    public static final RegistryObject<EntityType<DittoCloneEntity>> DITTO_CLONE =
            ENTITY_TYPES.register("ditto_clone",
                    () -> EntityType.Builder.of(DittoCloneEntity::new, MobCategory.MISC)
                        .sized(0.6F, 1.2F)
                        .clientTrackingRange(8)
                        .build(BenTenMod.MOD_ID + ":ditto_clone"));
    public static final RegistryObject<EntityType<OmnitrixCowEntity>> OMNITRIX_COW =
            ENTITY_TYPES.register("omnitrix_cow",
                    () -> EntityType.Builder.of(OmnitrixCowEntity::new, MobCategory.CREATURE)
                        .sized(0.9F, 1.4F)
                        .clientTrackingRange(10)
                        .build(BenTenMod.MOD_ID + ":omnitrix_cow"));
    public static final RegistryObject<EntityType<ForeverKnightEntity>> FOREVER_KNIGHT =
            ENTITY_TYPES.register("forever_knight",
                    () -> EntityType.Builder.of(ForeverKnightEntity::new, MobCategory.MONSTER)
                        .sized(0.6F, 1.95F)
                        .clientTrackingRange(8)
                        .build(BenTenMod.MOD_ID + ":forever_knight"));
    public static final RegistryObject<EntityType<PlumberEntity>> PLUMBER =
            ENTITY_TYPES.register("plumber",
                    () -> EntityType.Builder.of(PlumberEntity::new, MobCategory.MISC)
                        .sized(0.6F, 1.95F)
                        .clientTrackingRange(10)
                        .build(BenTenMod.MOD_ID + ":plumber"));
    public static final RegistryObject<EntityType<TechadonEntity>> TECHADON =
            ENTITY_TYPES.register("techadon",
                    () -> EntityType.Builder.of(TechadonEntity::new, MobCategory.MONSTER)
                        .sized(1.4F, 3.2F)
                        .clientTrackingRange(10)
                        .build(BenTenMod.MOD_ID + ":techadon"));
    public static final RegistryObject<EntityType<SixSixEntity>> SIXSIX =
            ENTITY_TYPES.register("sixsix",
                    () -> EntityType.Builder.of(SixSixEntity::new, MobCategory.MONSTER)
                        .sized(0.7F, 2.1F)
                        .clientTrackingRange(10)
                        .build(BenTenMod.MOD_ID + ":sixsix"));
    public static final RegistryObject<EntityType<SixSixMissileEntity>> SIXSIX_MISSILE =
            ENTITY_TYPES.register("sixsix_missile",
                    () -> EntityType.Builder
                        .<SixSixMissileEntity>of(SixSixMissileEntity::new, MobCategory.MISC)
                        .sized(0.3F, 0.3F)
                        .clientTrackingRange(6)
                        .updateInterval(2)
                        .build(BenTenMod.MOD_ID + ":sixsix_missile"));
    public static final RegistryObject<EntityType<CrystalShardEntity>> CRYSTAL_SHARD =
            ENTITY_TYPES.register("crystal_shard",
                    () -> EntityType.Builder
                        .<CrystalShardEntity>of(CrystalShardEntity::new, MobCategory.MISC)
                        .sized(0.3F, 0.3F)
                        .noSave()
                        .clientTrackingRange(6)
                        .updateInterval(2)
                        .build(BenTenMod.MOD_ID + ":crystal_shard"));
    public static final RegistryObject<EntityType<MutantFrogEntity>> MUTANT_FROG =
            ENTITY_TYPES.register("mutant_frog",
                    () -> EntityType.Builder.of(MutantFrogEntity::new, MobCategory.MONSTER)
                        .sized(1.2F, 1.0F)
                        .clientTrackingRange(8)
                        .build(BenTenMod.MOD_ID + ":mutant_frog"));
    public static final RegistryObject<EntityType<MutantBatEntity>> MUTANT_BAT =
            ENTITY_TYPES.register("mutant_bat",
                    () -> EntityType.Builder.of(MutantBatEntity::new, MobCategory.MONSTER)
                        .sized(1.0F, 0.9F)
                        .clientTrackingRange(8)
                        .build(BenTenMod.MOD_ID + ":mutant_bat"));
    public static final RegistryObject<EntityType<HeartShrineEntity>> HEART_SHRINE =
            ENTITY_TYPES.register("heart_shrine",
                    () -> EntityType.Builder.of(HeartShrineEntity::new, MobCategory.MISC)
                        .sized(2.0F, 3.0F)
                        .fireImmune()
                        .clientTrackingRange(10)
                        .build(BenTenMod.MOD_ID + ":heart_shrine"));
    // MISC: it belongs to the boss fight, and so needs no loot table
    public static final RegistryObject<EntityType<DiagonTentacleEntity>> DIAGON_TENTACLE =
            ENTITY_TYPES.register("diagon_tentacle",
                    () -> EntityType.Builder.of(DiagonTentacleEntity::new, MobCategory.MISC)
                        .sized(1.6F, 2.0F)
                        .fireImmune()
                        .clientTrackingRange(10)
                        .build(BenTenMod.MOD_ID + ":diagon_tentacle"));
    // MISC: what he drops is the fight's business, so he needs no loot table
    public static final RegistryObject<EntityType<DiagonEntity>> DIAGON =
            ENTITY_TYPES.register("diagon",
                    () -> EntityType.Builder.of(DiagonEntity::new, MobCategory.MISC)
                        .sized(3.0F, 4.0F)
                        .fireImmune()
                        .clientTrackingRange(10)
                        .updateInterval(2)
                        .build(BenTenMod.MOD_ID + ":diagon"));
    public static final RegistryObject<EntityType<HitboxPartEntity>> HITBOX_PART =
            ENTITY_TYPES.register("hitbox_part",
                    () -> EntityType.Builder
                        .<HitboxPartEntity>of(HitboxPartEntity::new, MobCategory.MISC)
                        .sized(0.5F, 0.5F)
                        .noSave()
                        .noSummon()
                        .fireImmune()
                        .clientTrackingRange(10)
                        .updateInterval(20)
                        .build(BenTenMod.MOD_ID + ":hitbox_part"));
    public static final RegistryObject<EntityType<LucubraEntity>> LUCUBRA =
            ENTITY_TYPES.register("lucubra",
                    () -> EntityType.Builder.of(LucubraEntity::new, MobCategory.MONSTER)
                        .sized(1.2F, 1.1F)
                        .clientTrackingRange(8)
                        .updateInterval(2)
                        .build(BenTenMod.MOD_ID + ":lucubra"));
    public static final RegistryObject<EntityType<EsotericaEntity>> ESOTERICA =
            ENTITY_TYPES.register("esoterica",
                    () -> EntityType.Builder.of(EsotericaEntity::new, MobCategory.MONSTER)
                        .sized(0.6F, 1.95F)
                        .clientTrackingRange(8)
                        .build(BenTenMod.MOD_ID + ":esoterica"));
    public static final RegistryObject<EntityType<EsotericBoltEntity>> ESOTERIC_BOLT =
            ENTITY_TYPES.register("esoteric_bolt",
                    () -> EntityType.Builder
                        .<EsotericBoltEntity>of(EsotericBoltEntity::new, MobCategory.MISC)
                        .sized(0.25F, 0.25F)
                        .noSave()
                        .clientTrackingRange(6)
                        .updateInterval(2)
                        .build(BenTenMod.MOD_ID + ":esoteric_bolt"));
    public static final RegistryObject<EntityType<RustbucketEntity>> RUSTBUCKET =
            ENTITY_TYPES.register("rustbucket",
                    () -> EntityType.Builder
                        .<RustbucketEntity>of(RustbucketEntity::new, MobCategory.MISC)
                        .sized(RustbucketBoxes.WIDTH, RustbucketBoxes.HEIGHT)
                        .fireImmune()
                        .clientTrackingRange(10)
                        .updateInterval(1)
                        .build(BenTenMod.MOD_ID + ":rustbucket"));
    public static final RegistryObject<EntityType<RustbucketMissileEntity>> RUSTBUCKET_MISSILE =
            ENTITY_TYPES.register("rustbucket_missile",
                    () -> EntityType.Builder
                        .<RustbucketMissileEntity>of(RustbucketMissileEntity::new, MobCategory.MISC)
                        .sized(0.3F, 0.3F)
                        .fireImmune()
                        .clientTrackingRange(6)
                        .updateInterval(2)
                        .build(BenTenMod.MOD_ID + ":rustbucket_missile"));
    public static final RegistryObject<EntityType<RustbucketPartEntity>> RUSTBUCKET_PART =
            ENTITY_TYPES.register("rustbucket_part",
                    () -> EntityType.Builder
                        .<RustbucketPartEntity>of(RustbucketPartEntity::new, MobCategory.MISC)
                        .sized(RustbucketBoxes.WIDTH, RustbucketBoxes.HEIGHT)
                        .noSave()
                        .noSummon()
                        .fireImmune()
                        .clientTrackingRange(10)
                        .updateInterval(20)
                        .build(BenTenMod.MOD_ID + ":rustbucket_part"));
    private static final Item.Properties spawn_egg_props = new Item.Properties();

    // register spawn eggs
    public static final RegistryObject<Item> CRAB_SPAWN_EGG =
            ItemInit.ITEMS.register("crab_spawn_egg",
                    () -> new ModSpawnEggItem(CRAB_ENTITY, 0xC4AA79, 0x7A5F22, spawn_egg_props));
    public static final RegistryObject<Item> VILGAX_SPAWN_EGG =
            ItemInit.ITEMS.register("vilgax_spawn_egg",
                    () -> new ModSpawnEggItem(VILGAX_ENTITY, 0x4D9A52, 0x6D1717, spawn_egg_props));
    public static final RegistryObject<Item> VILGAX_DRONE_SPAWN_EGG = ItemInit.ITEMS.register(
            "vilgax_drone_spawn_egg",
            () -> new ModSpawnEggItem(VILGAX_DRONE_ENTITY, 0x383838, 0xD23A3A, spawn_egg_props));
    public static final RegistryObject<Item> OMNITRIX_COW_SPAWN_EGG =
            ItemInit.ITEMS.register("omnitrix_cow_spawn_egg",
                    () -> new ModSpawnEggItem(OMNITRIX_COW, 0x15171B, 0x2FBF4A, spawn_egg_props));

    public static final RegistryObject<Item> TECHADON_SPAWN_EGG =
            ItemInit.ITEMS.register("techadon_spawn_egg",
                    () -> new ModSpawnEggItem(TECHADON, 0x3A3F46, 0xE02020, spawn_egg_props));

    public static final RegistryObject<Item> SIXSIX_SPAWN_EGG =
            ItemInit.ITEMS.register("sixsix_spawn_egg",
                    () -> new ModSpawnEggItem(SIXSIX, 0x5B4691, 0xFFA21F, spawn_egg_props));

    public static final RegistryObject<Item> FOREVER_KNIGHT_SPAWN_EGG =
            ItemInit.ITEMS.register("forever_knight_spawn_egg",
                    () -> new ModSpawnEggItem(FOREVER_KNIGHT, 0x3A3F4A, 0xB81C1C, spawn_egg_props));

    public static final RegistryObject<Item> PLUMBER_SPAWN_EGG =
            ItemInit.ITEMS.register("plumber_spawn_egg",
                    () -> new ModSpawnEggItem(PLUMBER, 0x2F333C, 0x2FD05A, spawn_egg_props));

    public static final RegistryObject<Item> MUTANT_FROG_SPAWN_EGG =
            ItemInit.ITEMS.register("mutant_frog_spawn_egg",
                    () -> new ModSpawnEggItem(MUTANT_FROG, 0x5C8A3C, 0x8A4FB0, spawn_egg_props));

    public static final RegistryObject<Item> MUTANT_BAT_SPAWN_EGG =
            ItemInit.ITEMS.register("mutant_bat_spawn_egg",
                    () -> new ModSpawnEggItem(MUTANT_BAT, 0x3A2A4A, 0xFF4FD8, spawn_egg_props));

    public static final RegistryObject<Item> LUCUBRA_SPAWN_EGG =
            ItemInit.ITEMS.register("lucubra_spawn_egg",
                    () -> new ModSpawnEggItem(LUCUBRA, 0x4F8A8B, 0xD8262C, spawn_egg_props));

    public static final RegistryObject<Item> ESOTERICA_SPAWN_EGG =
            ItemInit.ITEMS.register("esoterica_spawn_egg",
                    () -> new ModSpawnEggItem(ESOTERICA, 0x141116, 0xC9A227, spawn_egg_props));

    public static final RegistryObject<Item> DIAGON_SPAWN_EGG =
            ItemInit.ITEMS.register("diagon_spawn_egg",
                    () -> new ModSpawnEggItem(DIAGON, 0x3F8236, 0x5A4424, spawn_egg_props));

    private EntityTypesInit() {
        throw new IllegalStateException("Entity gen class");
    }

    private static <T extends Entity> EntityType<T> createStandardEntityType(String entity_name,
            EntityType.EntityFactory<T> factory, MobCategory classification, float width,
            float height) {
        return EntityType.Builder.of(factory, classification)
            .sized(width, height)
            .build(BenTenMod.MOD_ID + ":" + entity_name);
    }

    /** Loads this class so its entries are registered. */
    public static void init() {}
}
