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
package io.github.realyusufismail.bentenmod.gametest;

import net.minecraft.network.FriendlyByteBuf;
import io.netty.buffer.Unpooled;
import io.github.realyusufismail.bentenmod.OmnitrixNetwork;
import io.github.realyusufismail.bentenmod.BenTenMod;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import io.github.realyusufismail.bentenmod.entity.DiagonEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * Forge registration of {@link GameTestChecks}. Uses the shared {@code bentenmod:empty} structure.
 */
@GameTestHolder(BenTenMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ForgeGameTests {

    @GameTest(template = "empty")
    public static void crabHasAttributes(GameTestHelper helper) {
        GameTestChecks.crabHasAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void vilgaxHasAttributes(GameTestHelper helper) {
        GameTestChecks.vilgaxHasAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixCowHasAttributes(GameTestHelper helper) {
        GameTestChecks.omnitrixCowHasAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixCowLootDropsApples(GameTestHelper helper) {
        GameTestChecks.omnitrixCowLootDropsApples(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixCowSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.omnitrixCowSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = "empty")
    public static void foreverKnightHasAttributes(GameTestHelper helper) {
        GameTestChecks.foreverKnightHasAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void foreverKnightSlashesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.foreverKnightSlashesOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void foreverKnightBlockCutsFrontalDamage(GameTestHelper helper) {
        GameTestChecks.foreverKnightBlockCutsFrontalDamage(helper);
    }

    @GameTest(template = "empty")
    public static void foreverKnightLootDropsIron(GameTestHelper helper) {
        GameTestChecks.foreverKnightLootDropsIron(helper);
    }

    @GameTest(template = "empty")
    public static void foreverKnightSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.foreverKnightSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = "empty")
    public static void riftKeyRecipeResolves(GameTestHelper helper) {
        GameTestChecks.riftKeyRecipeResolves(helper);
    }

    @GameTest(template = "empty")
    public static void zsSkayrLootDropsMasterControlAndShard(GameTestHelper helper) {
        GameTestChecks.zsSkayrLootDropsMasterControlAndShard(helper);
    }

    @GameTest(template = "empty")
    public static void riftSavedDataSurvivesSaveAndLoad(GameTestHelper helper) {
        GameTestChecks.riftSavedDataSurvivesSaveAndLoad(helper);
    }

    @GameTest(template = "empty", batch = "rift_upkeep", timeoutTicks = 2000)
    public static void riftUpkeepsGateAndArrival(GameTestHelper helper) {
        GameTestChecks.riftUpkeepsGateAndArrival(helper, player(helper, "riftUpkeep"));
    }

    @GameTest(template = "empty", batch = "rift_landing")
    public static void riftReturnsToWhereThePlayerWas(GameTestHelper helper) {
        GameTestChecks.riftReturnsToWhereThePlayerWas(helper, player(helper, "riftLanding"));
    }

    @GameTest(template = "empty")
    public static void dimensionChangeResendsAbilitiesAndEffects(GameTestHelper helper) {
        GameTestChecks.dimensionChangeResendsAbilitiesAndEffects(helper);
    }

    @GameTest(template = "empty", batch = "rift_cancel")
    public static void riftCancelledTravelKeepsReturnPoint(GameTestHelper helper) {
        ServerPlayer player = player(helper, "riftCancelled");
        GameTestChecks.riftCancelledTravelKeepsReturnPoint(helper, player, () -> {
            Consumer<EntityTravelToDimensionEvent> cancel = event -> {
                if (event.getEntity() == player) {
                    event.setCanceled(true);
                }
            };
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                    EntityTravelToDimensionEvent.class, cancel);
            return () -> MinecraftForge.EVENT_BUS.unregister(cancel);
        });
    }

    @GameTest(template = "empty", batch = "rift_return", timeoutTicks = 2000)
    public static void riftReturnPointKeptUntilLeaving(GameTestHelper helper) {
        GameTestChecks.riftReturnPointKeptUntilLeaving(helper, player(helper, "riftReturn"));
    }

    @GameTest(template = "empty", batch = "rift_fallback")
    public static void riftLeaveFallsBackSafely(GameTestHelper helper) {
        GameTestChecks.riftLeaveFallsBackSafely(helper, player(helper, "riftFallback"));
    }

    @GameTest(template = "empty", batch = "rift_stale")
    public static void riftFightIdsGoStale(GameTestHelper helper) {
        GameTestChecks.riftFightIdsGoStale(helper);
    }

    @GameTest(template = "empty", batch = "rift_loot", timeoutTicks = 2000)
    public static void riftUnpaidLootPaidOnce(GameTestHelper helper) {
        GameTestChecks.riftUnpaidLootPaidOnce(helper);
    }

    @GameTest(template = "empty", batch = "rift_key")
    public static void riftKeyComesBackAfterRiftDeath(GameTestHelper helper) {
        GameTestChecks.riftKeyComesBackAfterRiftDeath(helper, player(helper, "riftKeyBack"));
    }

    @GameTest(template = "empty")
    public static void riftKeyOpensOnePortal(GameTestHelper helper) {
        GameTestChecks.riftKeyOpensOnePortal(helper, player(helper, "riftKeyOpens"));
    }

    // a real player in the world makes far-off clones and guards of other tests despawn
    @GameTest(template = "empty", batch = "rift_portal", timeoutTicks = 200)
    public static void riftPortalTakesPlayersNotMobs(GameTestHelper helper) {
        GameTestChecks.riftPortalTakesPlayersNotMobs(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void riftPortalCloses(GameTestHelper helper) {
        GameTestChecks.riftPortalCloses(helper);
    }

    @GameTest(template = "empty", batch = "rift_gate")
    public static void riftOldExitGateRemovesItself(GameTestHelper helper) {
        GameTestChecks.riftOldExitGateRemovesItself(helper);
    }

    @GameTest(template = "empty", batch = "rift", timeoutTicks = 300)
    public static void riftTravelRoundTrip(GameTestHelper helper) {
        GameTestChecks.riftTravelRoundTrip(helper, advancementPlayer(helper, "riftRoundTrip"),
                player(helper, "riftJoiner"));
    }

    @GameTest(template = "empty", batch = "rift_guards")
    public static void riftRefusesOutsideTravelAndHunters(GameTestHelper helper) {
        GameTestChecks.riftRefusesOutsideTravelAndHunters(helper, player(helper, "riftGuards"));
    }

    @GameTest(template = "empty", batch = "rift_arena")
    public static void riftArenaBuildsAndRestores(GameTestHelper helper) {
        GameTestChecks.riftArenaBuildsAndRestores(helper);
    }

    @GameTest(template = "empty")
    public static void diagonRiftDataLoaded(GameTestHelper helper) {
        GameTestChecks.diagonRiftDataLoaded(helper);
    }

    @GameTest(template = "empty")
    public static void diagonRiftDimensionExists(GameTestHelper helper) {
        GameTestChecks.diagonRiftDimensionExists(helper);
    }

    @GameTest(template = "empty")
    public static void creativeTabListsEveryItemOnce(GameTestHelper helper) {
        GameTestChecks.creativeTabListsEveryItemOnce(helper);
    }

    @GameTest(template = "empty")
    public static void tallFormsRefusedInLowTunnel(GameTestHelper helper) {
        GameTestChecks.tallFormsRefusedInLowTunnel(helper,
                player(helper, "tallFormsRefusedInLowTunnel"));
    }

    @GameTest(template = "empty")
    public static void sixsixHasAttributes(GameTestHelper helper) {
        GameTestChecks.sixsixHasAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void sixsixBladesHurtOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.sixsixBladesHurtOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void sixsixMissilesFlyOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.sixsixMissilesFlyOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void sixsixCirclesThenAttacks(GameTestHelper helper) {
        GameTestChecks.sixsixCirclesThenAttacks(helper);
    }

    @GameTest(template = "empty")
    public static void sixsixOutrunsASprintingPlayer(GameTestHelper helper) {
        GameTestChecks.sixsixOutrunsASprintingPlayer(helper);
    }

    @GameTest(template = "empty")
    public static void sixsixLootAlwaysDropsBlade(GameTestHelper helper) {
        GameTestChecks.sixsixLootAlwaysDropsBlade(helper);
    }

    @GameTest(template = "empty")
    public static void sixsixHuntsOnlyOmnitrixWearers(GameTestHelper helper) {
        GameTestChecks.sixsixHuntsOnlyOmnitrixWearers(helper,
                player(helper, "sixsixHuntsOnlyOmnitrixWearers"));
    }

    @GameTest(template = "empty")
    public static void sixsixFliesInAboveHisMark(GameTestHelper helper) {
        GameTestChecks.sixsixFliesInAboveHisMark(helper,
                player(helper, "sixsixFliesInAboveHisMark"));
    }

    @GameTest(template = "empty")
    public static void techadonHasAttributes(GameTestHelper helper) {
        GameTestChecks.techadonHasAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void techadonCannonFiresOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.techadonCannonFiresOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void techadonStompHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.techadonStompHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void techadonLootAlwaysDropsCore(GameTestHelper helper) {
        GameTestChecks.techadonLootAlwaysDropsCore(helper);
    }

    @GameTest(template = "empty")
    public static void techadonSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.techadonSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = "empty")
    public static void mutantFrogHasAttributes(GameTestHelper helper) {
        GameTestChecks.mutantFrogHasAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void mutantFrogLeapHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.mutantFrogLeapHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void mutantFrogTongueHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.mutantFrogTongueHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void mutantFrogLootDrops(GameTestHelper helper) {
        GameTestChecks.mutantFrogLootDrops(helper);
    }

    @GameTest(template = "empty")
    public static void mutantFrogSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.mutantFrogSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = "empty")
    public static void mutantBatHasAttributes(GameTestHelper helper) {
        GameTestChecks.mutantBatHasAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void mutantBatSwoopHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.mutantBatSwoopHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void mutantBatScreechSlowsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.mutantBatScreechSlowsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void mutantBatLootDrops(GameTestHelper helper) {
        GameTestChecks.mutantBatLootDrops(helper);
    }

    @GameTest(template = "empty")
    public static void mutantBatSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.mutantBatSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = "empty")
    public static void flyingMobsCanFly(GameTestHelper helper) {
        GameTestChecks.flyingMobsCanFly(helper);
    }

    @GameTest(template = "empty")
    public static void livingNullVoidMobsHaveAttributes(GameTestHelper helper) {
        GameTestChecks.livingNullVoidMobsHaveAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void nullVoidLootTablesContainDrops(GameTestHelper helper) {
        GameTestChecks.nullVoidLootTablesContainDrops(helper);
    }

    @GameTest(template = "empty")
    public static void prisonVaultUsesKeyAndOpens(GameTestHelper helper) {
        GameTestChecks.prisonVaultUsesKeyAndOpens(helper,
                player(helper, "prisonVaultUsesKeyAndOpens"));
    }

    @GameTest(template = "empty")
    public static void nullVoidGliderSlowsFalling(GameTestHelper helper) {
        GameTestChecks.nullVoidGliderSlowsFalling(helper,
                player(helper, "nullVoidGliderSlowsFalling"));
    }

    @GameTest(template = "empty")
    public static void toolsHaveVanillaStats(GameTestHelper helper) {
        GameTestChecks.toolsHaveVanillaStats(helper, player(helper, "toolsHaveVanillaStats"));
    }

    @GameTest(template = "empty")
    public static void plumberBlasterRecipeLoads(GameTestHelper helper) {
        GameTestChecks.plumberBlasterRecipeLoads(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void prisonWardenRespectsPrisonerCap(GameTestHelper helper) {
        GameTestChecks.prisonWardenRespectsPrisonerCap(helper);
    }

    @GameTest(template = "empty")
    public static void vilgaxSwitchesPhaseAtHalfHealth(GameTestHelper helper) {
        GameTestChecks.vilgaxSwitchesPhaseAtHalfHealth(helper);
    }

    @GameTest(template = "empty")
    public static void deadVilgaxDropsItsSwing(GameTestHelper helper) {
        GameTestChecks.deadVilgaxDropsItsSwing(helper);
    }

    @GameTest(template = "empty")
    public static void deadKraabDropsItsClaw(GameTestHelper helper) {
        GameTestChecks.deadKraabDropsItsClaw(helper);
    }

    @GameTest(template = "empty")
    public static void vilgaxBodyLastsForItsCollapse(GameTestHelper helper) {
        GameTestChecks.vilgaxBodyLastsForItsCollapse(helper);
    }

    @GameTest(template = "empty")
    public static void vilgaxMeleeDamagesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.vilgaxMeleeDamagesOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void kraabAttacksOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.kraabAttacksOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void kraabBoltLeavesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.kraabBoltLeavesOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void droneStrikesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.droneStrikesOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void prisonerSwingsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.prisonerSwingsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void wardenBatonLandsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.wardenBatonLandsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void wardenGuardsAppearOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.wardenGuardsAppearOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void lepidopterranSpitLeavesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.lepidopterranSpitLeavesOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void guardianBeamPullsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.guardianBeamPullsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void zsSkayrBoltLeavesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.zsSkayrBoltLeavesOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void vilgaxMeleeCancelsWhenTargetLeavesReach(GameTestHelper helper) {
        GameTestChecks.vilgaxMeleeCancelsWhenTargetLeavesReach(helper);
    }

    @GameTest(template = "empty")
    public static void vilgaxSlamLandsAfterWindUp(GameTestHelper helper) {
        GameTestChecks.vilgaxSlamLandsAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void kraabLootDropsClaw(GameTestHelper helper) {
        GameTestChecks.kraabLootDropsClaw(helper);
    }

    @GameTest(template = "empty")
    public static void vilgaxLootDropsCore(GameTestHelper helper) {
        GameTestChecks.vilgaxLootDropsCore(helper);
    }

    @GameTest(template = "empty")
    public static void vilgaxBeaconRecipeLoads(GameTestHelper helper) {
        GameTestChecks.vilgaxBeaconRecipeLoads(helper);
    }

    @GameTest(template = "empty")
    public static void nullVoidWorldgenDataLoaded(GameTestHelper helper) {
        GameTestChecks.nullVoidWorldgenDataLoaded(helper);
    }

    @GameTest(template = "empty")
    public static void nullVoidDimensionExists(GameTestHelper helper) {
        GameTestChecks.nullVoidDimensionExists(helper);
    }

    @GameTest(template = "empty", batch = "null_void_projector")
    public static void nullVoidProjectorRoundTrips(GameTestHelper helper) {
        GameTestChecks.nullVoidProjectorRoundTrips(helper,
                player(helper, "nullVoidProjectorRoundTrips"));
    }

    @GameTest(template = "empty")
    public static void zsSkayrAttributesAndLoot(GameTestHelper helper) {
        GameTestChecks.zsSkayrAttributesAndLoot(helper);
    }

    @GameTest(template = "empty")
    public static void masterControlUnlocksAliensAndDisablesTimeout(GameTestHelper helper) {
        GameTestChecks.masterControlUnlocksAliensAndDisablesTimeout(helper,
                player(helper, "masterControlUnlocksAliensAndDisablesTimeout"));
    }

    @GameTest(template = "empty")
    public static void masterControlRequiresWatch(GameTestHelper helper) {
        GameTestChecks.masterControlRequiresWatch(helper,
                player(helper, "masterControlRequiresWatch"));
    }

    @GameTest(template = "empty")
    public static void nullCrystalOreDropsCrystal(GameTestHelper helper) {
        GameTestChecks.nullCrystalOreDropsCrystal(helper);
    }

    @GameTest(template = "empty")
    public static void nullVoidProjectorRecipeLoads(GameTestHelper helper) {
        GameTestChecks.nullVoidProjectorRecipeLoads(helper);
    }

    @GameTest(template = "empty")
    public static void cutInAsksForTheAlienOnce(GameTestHelper helper) {
        GameTestChecks.cutInAsksForTheAlienOnce(helper);
    }

    @GameTest(template = "empty")
    public static void powerKeyRepeatsAfterRespawn(GameTestHelper helper) {
        GameTestChecks.powerKeyRepeatsAfterRespawn(helper);
    }

    @GameTest(template = "empty")
    public static void xlr8RunsOnWater(GameTestHelper helper) {
        GameTestChecks.xlr8RunsOnWater(helper, player(helper, "xlr8RunsOnWater"));
    }

    @GameTest(template = "empty")
    public static void starterGliderFallsBackToChest(GameTestHelper helper) {
        GameTestChecks.starterGliderFallsBackToChest(helper,
                player(helper, "starterGliderFallsBackToChest"));
    }

    @GameTest(template = "empty", batch = "null_void_terrain")
    public static void nullVoidHasIslandsWherePlayersArrive(GameTestHelper helper) {
        GameTestChecks.nullVoidHasIslandsWherePlayersArrive(helper);
    }

    @GameTest(template = "empty", batch = "null_void_projector", timeoutTicks = 200)
    public static void nullVoidLandingIsSolid(GameTestHelper helper) {
        GameTestChecks.nullVoidLandingIsSolid(helper, player(helper, "nullVoidLandingIsSolid"));
    }

    @GameTest(template = "empty", batch = "null_void_projector", timeoutTicks = 200)
    public static void nullVoidRescuesFallenPlayers(GameTestHelper helper) {
        GameTestChecks.nullVoidRescuesFallenPlayers(helper,
                player(helper, "nullVoidRescuesFallenPlayers"));
    }

    @GameTest(template = "empty")
    public static void nullVoidMobsNeedGround(GameTestHelper helper) {
        GameTestChecks.nullVoidMobsNeedGround(helper);
    }

    @GameTest(template = "empty")
    public static void nullVoidLandingKeepsFromEdges(GameTestHelper helper) {
        GameTestChecks.nullVoidLandingKeepsFromEdges(helper);
    }

    @GameTest(template = "empty")
    public static void prisonChestLoot(GameTestHelper helper) {
        GameTestChecks.prisonChestLoot(helper);
    }

    @GameTest(template = "empty")
    public static void nullVoidFortressChestLoot(GameTestHelper helper) {
        GameTestChecks.nullVoidFortressChestLoot(helper);
    }

    @GameTest(template = "empty")
    public static void hunterSpawnSchedulePersistsAndIsOneShot(GameTestHelper helper) {
        GameTestChecks.hunterSpawnSchedulePersistsAndIsOneShot(helper);
    }

    @GameTest(template = "empty")
    public static void equippedPlayerMigrationSchedulesKraab(GameTestHelper helper) {
        GameTestChecks.equippedPlayerMigrationSchedulesKraab(helper,
                player(helper, "equippedPlayerMigrationSchedulesKraab"));
    }

    @GameTest(template = "empty")
    public static void oreFeaturesLoaded(GameTestHelper helper) {
        GameTestChecks.oreFeaturesLoaded(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixCrashSiteFeatureRegistered(GameTestHelper helper) {
        GameTestChecks.omnitrixCrashSiteFeatureRegistered(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixPodDropsWatch(GameTestHelper helper) {
        GameTestChecks.omnitrixPodDropsWatch(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixCrafterWatchRecipeLoaded(GameTestHelper helper) {
        GameTestChecks.omnitrixCrafterWatchRecipeLoaded(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixScanUnlocksWildmutt(GameTestHelper helper) {
        GameTestChecks.omnitrixScanUnlocksWildmutt(helper,
                player(helper, "omnitrixScanUnlocksWildmutt"));
    }

    @GameTest(template = "empty")
    public static void omnitrixRepeatScanIsSafe(GameTestHelper helper) {
        GameTestChecks.omnitrixRepeatScanIsSafe(helper, player(helper, "omnitrixRepeatScanIsSafe"));
    }

    @GameTest(template = "empty")
    public static void omnitrixScanRequiresEquippedAndUntransformedPlayer(GameTestHelper helper) {
        GameTestChecks.omnitrixScanRequiresEquippedAndUntransformedPlayer(helper,
                player(helper, "omnitrixScanRequiresEquippedAndUntransformedPlayer"));
    }

    @GameTest(template = "empty")
    public static void omnitrixScanBuddingAmethystUnlocksDiamondhead(GameTestHelper helper) {
        GameTestChecks.omnitrixScanBuddingAmethystUnlocksDiamondhead(helper,
                player(helper, "omnitrixScanBuddingAmethystUnlocksDiamondhead"));
    }

    @GameTest(template = "empty")
    public static void recipesReachPlayers(GameTestHelper helper) {
        GameTestChecks.recipesReachPlayers(helper);
    }

    @GameTest(template = "empty")
    public static void recipesLoaded(GameTestHelper helper) {
        GameTestChecks.recipesLoaded(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixCrafterPlaces(GameTestHelper helper) {
        GameTestChecks.omnitrixCrafterPlaces(helper);
    }

    @GameTest(template = "empty")
    public static void aliensLoaded(GameTestHelper helper) {
        GameTestChecks.aliensLoaded(helper);
    }

    @GameTest(template = "empty")
    public static void alienTransformAnimationIsPerPlayer(GameTestHelper helper) {
        GameTestChecks.alienTransformAnimationIsPerPlayer(helper);
    }

    @GameTest(template = "empty")
    public static void omnitrixTransformIsServerValidated(GameTestHelper helper) {
        GameTestChecks.omnitrixTransformIsServerValidated(helper,
                player(helper, "omnitrixTransformIsServerValidated"));
    }

    @GameTest(template = "empty")
    public static void omnitrixWatchEquipsAndConsumes(GameTestHelper helper) {
        GameTestChecks.omnitrixWatchEquipsAndConsumes(helper,
                player(helper, "omnitrixWatchEquipsAndConsumes"));
    }

    @GameTest(template = "empty")
    public static void omnitrixSecondUseDoesNotConsume(GameTestHelper helper) {
        GameTestChecks.omnitrixSecondUseDoesNotConsume(helper,
                player(helper, "omnitrixSecondUseDoesNotConsume"));
    }

    @GameTest(template = "empty")
    public static void omnitrixEquippedStateRoundTrips(GameTestHelper helper) {
        GameTestChecks.omnitrixEquippedStateRoundTrips(helper,
                player(helper, "omnitrixEquippedStateRoundTrips"));
    }

    @GameTest(template = "empty")
    public static void omnitrixTimeoutReverts(GameTestHelper helper) {
        GameTestChecks.omnitrixTimeoutReverts(helper, player(helper, "omnitrixTimeoutReverts"));
    }

    @GameTest(template = "empty")
    public static void shotsClearALowWall(GameTestHelper helper) {
        GameTestChecks.shotsClearALowWall(helper, player(helper, "shotsClearALowWall"));
    }

    @GameTest(template = "empty")
    public static void huntersLeaveCreativePlayersAlone(GameTestHelper helper) {
        GameTestChecks.huntersLeaveCreativePlayersAlone(helper,
                player(helper, "huntersLeaveCreative"));
    }

    @GameTest(template = "empty")
    public static void dialGroupsAliensInTens(GameTestHelper helper) {
        GameTestChecks.dialGroupsAliensInTens(helper);
    }

    @GameTest(template = "empty")
    public static void diamondheadFiresCrystalShards(GameTestHelper helper) {
        GameTestChecks.diamondheadFiresCrystalShards(helper,
                player(helper, "diamondheadFiresCrystalShards"));
    }

    @GameTest(template = "empty")
    public static void heatblastPowerSpawnsFireball(GameTestHelper helper) {
        GameTestChecks.heatblastPowerSpawnsFireball(helper,
                player(helper, "heatblastPowerSpawnsFireball"));
    }

    @GameTest(template = "empty")
    public static void alienPowerCooldownBlocksImmediateUse(GameTestHelper helper) {
        GameTestChecks.alienPowerCooldownBlocksImmediateUse(helper,
                player(helper, "alienPowerCooldownBlocksImmediateUse"));
    }

    @GameTest(template = "empty")
    public static void alienEyeHeightTracksTransformation(GameTestHelper helper) {
        GameTestChecks.alienEyeHeightTracksTransformation(helper,
                player(helper, "alienEyeHeightTracksTransformation"));
    }

    @GameTest(template = "empty")
    public static void heatblastFireballDamagesVilgax(GameTestHelper helper) {
        GameTestChecks.heatblastFireballDamagesVilgax(helper,
                player(helper, "heatblastFireballDamagesVilgax"));
    }

    @GameTest(template = "empty")
    public static void fourArmsSlamDamagesVilgax(GameTestHelper helper) {
        GameTestChecks.fourArmsSlamDamagesVilgax(helper,
                player(helper, "fourArmsSlamDamagesVilgax"));
    }

    @GameTest(template = "empty")
    public static void fourArmsComboCyclesAndHaymaker(GameTestHelper helper) {
        GameTestChecks.fourArmsComboCyclesAndHaymaker(helper,
                player(helper, "fourArmsComboCyclesAndHaymaker"));
    }

    @GameTest(template = "empty")
    public static void fourArmsLoaderHookAdvancesCombo(GameTestHelper helper) {
        GameTestChecks.fourArmsLoaderHookAdvancesCombo(helper,
                player(helper, "fourArmsLoaderHookAdvancesCombo"));
    }

    @GameTest(template = "empty")
    public static void fourArmsGuardCutsFrontalDamage(GameTestHelper helper) {
        GameTestChecks.fourArmsGuardCutsFrontalDamage(helper,
                player(helper, "fourArmsGuardCutsFrontalDamage"));
    }

    @GameTest(template = "empty")
    public static void fourArmsThunderClap(GameTestHelper helper) {
        GameTestChecks.fourArmsThunderClap(helper, player(helper, "fourArmsThunderClap"));
    }

    @GameTest(template = "empty")
    public static void alienHudSnapshotCarriesFourArms(GameTestHelper helper) {
        GameTestChecks.alienHudSnapshotCarriesFourArms(helper,
                player(helper, "alienHudSnapshotCarriesFourArms"));
    }

    @GameTest(template = "empty")
    public static void fourArmsGuardRealHurt(GameTestHelper helper) {
        GameTestChecks.fourArmsGuardRealHurt(helper);
    }

    @GameTest(template = "empty")
    public static void originalSeriesDnaSourcesUnlock(GameTestHelper helper) {
        GameTestChecks.originalSeriesDnaSourcesUnlock(helper,
                player(helper, "originalSeriesDnaSourcesUnlock"));
    }

    @GameTest(template = "empty")
    public static void cannonRollMovesPlayerAndHitsMobs(GameTestHelper helper) {
        GameTestChecks.cannonRollMovesPlayerAndHitsMobs(helper,
                player(helper, "cannonRollMovesPlayerAndHitsMobs"));
    }

    @GameTest(template = "empty")
    public static void cannonRollStopsAtWall(GameTestHelper helper) {
        GameTestChecks.cannonRollStopsAtWall(helper, player(helper, "cannonRollStopsAtWall"));
    }

    @GameTest(template = "empty")
    public static void vineGrabPullsMobCloser(GameTestHelper helper) {
        GameTestChecks.vineGrabPullsMobCloser(helper, player(helper, "vineGrabPullsMobCloser"));
    }

    @GameTest(template = "empty")
    public static void vineGrabPullsPlayerToBlock(GameTestHelper helper) {
        GameTestChecks.vineGrabPullsPlayerToBlock(helper,
                player(helper, "vineGrabPullsPlayerToBlock"));
    }

    @GameTest(template = "empty")
    public static void vineGrabWithNothingInRangeKeepsCooldown(GameTestHelper helper) {
        GameTestChecks.vineGrabWithNothingInRangeKeepsCooldown(helper,
                player(helper, "vineGrabWithNothingInRangeKeepsCooldown"));
    }

    @GameTest(template = "empty")
    public static void dittoSplitSpawnsClonesThatExpire(GameTestHelper helper) {
        GameTestChecks.dittoSplitSpawnsClonesThatExpire(helper,
                player(helper, "dittoSplitSpawnsClonesThatExpire"));
    }

    @GameTest(template = "empty")
    public static void eyeBeamDamagesAndIgnitesTarget(GameTestHelper helper) {
        GameTestChecks.eyeBeamDamagesAndIgnitesTarget(helper,
                player(helper, "eyeBeamDamagesAndIgnitesTarget"));
    }

    @GameTest(template = "empty")
    public static void eyeBeamIsBlockedByWalls(GameTestHelper helper) {
        GameTestChecks.eyeBeamIsBlockedByWalls(helper, player(helper, "eyeBeamIsBlockedByWalls"));
    }

    @GameTest(template = "empty")
    public static void vineGrabRefusesBossesAndOwnClones(GameTestHelper helper) {
        GameTestChecks.vineGrabRefusesBossesAndOwnClones(helper,
                player(helper, "vineGrabRefusesBossesAndOwnClones"));
    }

    @GameTest(template = "empty")
    public static void vineGrabIgnoresGrassInTheWay(GameTestHelper helper) {
        GameTestChecks.vineGrabIgnoresGrassInTheWay(helper,
                player(helper, "vineGrabIgnoresGrassInTheWay"));
    }

    @GameTest(template = "empty")
    public static void cannonRollEndsOnRevert(GameTestHelper helper) {
        GameTestChecks.cannonRollEndsOnRevert(helper, player(helper, "cannonRollEndsOnRevert"));
    }

    @GameTest(template = "empty")
    public static void cannonRollEndsWhenPowerIsGone(GameTestHelper helper) {
        GameTestChecks.cannonRollEndsWhenPowerIsGone(helper,
                player(helper, "cannonRollEndsWhenPowerIsGone"));
    }

    @GameTest(template = "empty")
    public static void cannonRollClimbsSlabs(GameTestHelper helper) {
        GameTestChecks.cannonRollClimbsSlabs(helper, player(helper, "cannonRollClimbsSlabs"));
    }

    @GameTest(template = "empty")
    public static void eyeBeamSkipsOwnersClone(GameTestHelper helper) {
        GameTestChecks.eyeBeamSkipsOwnersClone(helper, player(helper, "eyeBeamSkipsOwnersClone"));
    }

    @GameTest(template = "empty")
    public static void armorLayerTexturesExist(GameTestHelper helper) {
        GameTestChecks.armorLayerTexturesExist(helper);
    }

    @GameTest(template = "empty")
    public static void plumberBoltDealsFixedDamage(GameTestHelper helper) {
        GameTestChecks.plumberBoltDealsFixedDamage(helper,
                player(helper, "plumberBoltDealsFixedDamage"));
    }

    @GameTest(template = "empty")
    public static void nullVoidProjectorOpensPortal(GameTestHelper helper) {
        GameTestChecks.nullVoidProjectorOpensPortal(helper,
                player(helper, "nullVoidProjectorOpensPortal"));
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void nullVoidPortalPullsZombie(GameTestHelper helper) {
        GameTestChecks.nullVoidPortalPullsZombie(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void nullVoidPortalResistsBosses(GameTestHelper helper) {
        GameTestChecks.nullVoidPortalResistsBosses(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void nullVoidPortalCloses(GameTestHelper helper) {
        GameTestChecks.nullVoidPortalCloses(helper);
    }

    @GameTest(template = "empty")
    public static void bossChatterRespectsCooldown(GameTestHelper helper) {
        GameTestChecks.bossChatterRespectsCooldown(helper,
                player(helper, "bossChatterRespectsCooldown"));
    }

    @GameTest(template = "empty")
    public static void nullVoidLandingUsesNearbySurface(GameTestHelper helper) {
        GameTestChecks.nullVoidLandingUsesNearbySurface(helper);
    }

    @GameTest(template = "empty")
    public static void creativeCanTransformWithoutUnlocking(GameTestHelper helper) {
        GameTestChecks.creativeCanTransformWithoutUnlocking(helper,
                player(helper, "creativeCanTransformWithoutUnlocking"));
    }

    @GameTest(template = "empty")
    public static void timeoutStartsRechargeAndBlocksTransform(GameTestHelper helper) {
        GameTestChecks.timeoutStartsRechargeAndBlocksTransform(helper,
                player(helper, "timeoutStartsRechargeAndBlocksTransform"));
    }

    @GameTest(template = "empty")
    public static void manualRevertSkipsRecharge(GameTestHelper helper) {
        GameTestChecks.manualRevertSkipsRecharge(helper,
                player(helper, "manualRevertSkipsRecharge"));
    }

    @GameTest(template = "empty")
    public static void deathRevertsToHuman(GameTestHelper helper) {
        GameTestChecks.deathRevertsToHuman(helper, player(helper, "deathRevertsToHuman"));
    }

    @GameTest(template = "empty")
    public static void failSafeCancelsLethalHit(GameTestHelper helper) {
        GameTestChecks.failSafeCancelsLethalHit(helper, player(helper, "failSafeCancelsLethalHit"));
    }

    @GameTest(template = "empty")
    public static void failSafeLoaderHook(GameTestHelper helper) {
        GameTestChecks.failSafeLoaderHook(helper, player(helper, "failSafeLoaderHook"),
                (player, source) -> !net.minecraftforge.common.MinecraftForge.EVENT_BUS
                    .post(new net.minecraftforge.event.entity.living.LivingDeathEvent(player,
                            source)));
    }

    @GameTest(template = "empty")
    public static void masterControlHasNoRecharge(GameTestHelper helper) {
        GameTestChecks.masterControlHasNoRecharge(helper,
                player(helper, "masterControlHasNoRecharge"));
    }

    @GameTest(template = "empty")
    public static void guideIsGivenOnceOnJoin(GameTestHelper helper) {
        GameTestChecks.guideIsGivenOnceOnJoin(helper, player(helper, "guideIsGivenOnceOnJoin"));
    }

    @GameTest(template = "empty")
    public static void heatblastSetGrantsAndRevokesFlight(GameTestHelper helper) {
        GameTestChecks.heatblastSetGrantsAndRevokesFlight(helper,
                player(helper, "heatblastSetGrantsAndRevokesFlight"));
    }

    @GameTest(template = "empty")
    public static void fourArmsSetWorks(GameTestHelper helper) {
        GameTestChecks.fourArmsSetWorks(helper, player(helper, "fourArmsSetWorks"));
    }

    @GameTest(template = "empty")
    public static void legendaryNeedsFullSet(GameTestHelper helper) {
        GameTestChecks.legendaryNeedsFullSet(helper, player(helper, "legendaryNeedsFullSet"));
    }

    @GameTest(template = "empty")
    public static void advancementTreesLoad(GameTestHelper helper) {
        GameTestChecks.advancementTreesLoad(helper);
    }

    @GameTest(template = "empty")
    public static void glowMasksMatchTheirTextures(GameTestHelper helper) {
        GameTestChecks.glowMasksMatchTheirTextures(helper);
    }

    @GameTest(template = "empty")
    public static void aTextureWithoutAGlowMaskHasNoGlow(GameTestHelper helper) {
        GameTestChecks.aTextureWithoutAGlowMaskHasNoGlow(helper);
    }

    @GameTest(template = "empty")
    public static void guideEntriesHaveTheirText(GameTestHelper helper) {
        FieldGuideTestChecks.guideEntriesHaveTheirText(helper);
    }

    @GameTest(template = "empty")
    public static void guideAliensComeFromTheData(GameTestHelper helper) {
        FieldGuideTestChecks.guideAliensComeFromTheData(helper);
    }

    @GameTest(template = "empty")
    public static void guideTextFitsThePages(GameTestHelper helper) {
        FieldGuideTestChecks.guideTextFitsThePages(helper);
    }

    @GameTest(template = "empty")
    public static void guideGoalsAreTheAdvancements(GameTestHelper helper) {
        FieldGuideTestChecks.guideGoalsAreTheAdvancements(helper);
    }

    @GameTest(template = "empty")
    public static void advancementsHaveText(GameTestHelper helper) {
        GameTestChecks.advancementsHaveText(helper);
    }

    @GameTest(template = "empty")
    public static void storyAdvancementsFromOmnitrixHooks(GameTestHelper helper) {
        GameTestChecks.storyAdvancementsFromOmnitrixHooks(helper,
                advancementPlayer(helper, "storyAdvancementsFromOmnitrixHooks"));
    }

    @GameTest(template = "empty")
    public static void storyAdvancementsFromWorldHooks(GameTestHelper helper) {
        GameTestChecks.storyAdvancementsFromWorldHooks(helper,
                advancementPlayer(helper, "storyAdvancementsFromWorldHooks"), true);
    }

    @GameTest(template = "empty")
    public static void batch2DnaSourcesUnlock(GameTestHelper helper) {
        GameTestChecks.batch2DnaSourcesUnlock(helper, player(helper, "batch2DnaSources"));
    }

    @GameTest(template = "empty")
    public static void cosmicRayChargesThenHits(GameTestHelper helper) {
        GameTestChecks.cosmicRayChargesThenHits(helper, player(helper, "cosmicRayCharges"));
    }

    @GameTest(template = "empty")
    public static void cosmicRayCancelledByRevert(GameTestHelper helper) {
        GameTestChecks.cosmicRayCancelledByRevert(helper, player(helper, "cosmicRayCancell"));
    }

    @GameTest(template = "empty")
    public static void howlHitsOnlyInFront(GameTestHelper helper) {
        GameTestChecks.howlHitsOnlyInFront(helper, player(helper, "howlHitsOnlyInFr"));
    }

    @GameTest(template = "empty")
    public static void bandageGrabPullsAndBinds(GameTestHelper helper) {
        GameTestChecks.bandageGrabPullsAndBinds(helper, player(helper, "bandageGrabPulls"));
    }

    @GameTest(template = "empty")
    public static void lightningStrikeChains(GameTestHelper helper) {
        GameTestChecks.lightningStrikeChains(helper, player(helper, "lightningStrikeC"));
    }

    @GameTest(template = "empty")
    public static void wayBigRefusedWithoutRoom(GameTestHelper helper) {
        GameTestChecks.wayBigRefusedWithoutRoom(helper, player(helper, "wayBigRefusedWit"));
    }

    @GameTest(template = "empty")
    public static void wayBigShiftsAwayFromWall(GameTestHelper helper) {
        GameTestChecks.wayBigShiftsAwayFromWall(helper, player(helper, "wayBigShiftsAway"));
    }

    @GameTest(template = "empty")
    public static void wayBigRevertsWhenRoomIsLost(GameTestHelper helper) {
        GameTestChecks.wayBigRevertsWhenRoomIsLost(helper, player(helper, "wayBigRevertsWhe"));
    }

    @GameTest(template = "empty")
    public static void wayBigSizeAndStepRestored(GameTestHelper helper) {
        GameTestChecks.wayBigSizeAndStepRestored(helper, player(helper, "wayBigSizeAndSte"));
    }

    /**
     * Forge's PlayerAdvancements refuses to grant anything to a FakePlayer, so the advancement
     * tests use a plain ServerPlayer with a connection that drops every packet.
     */
    private static ServerPlayer advancementPlayer(GameTestHelper helper, String name) {
        var server = helper.getLevel().getServer();
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(),
                new GameProfile(UUID.randomUUID(), name));
        new net.minecraft.server.network.ServerGamePacketListenerImpl(server,
                new net.minecraft.network.Connection(
                        net.minecraft.network.protocol.PacketFlow.CLIENTBOUND),
                player) {
            @Override
            public void send(net.minecraft.network.protocol.Packet<?> packet) {}
        };
        return player;
    }

    @GameTest(template = "empty", batch = "rift_fight", timeoutTicks = 2000)
    public static void riftFightSpawnsBossAndShrines(GameTestHelper helper) {
        GameTestChecks.riftFightSpawnsBossAndShrines(helper);
    }

    @GameTest(template = "empty", batch = "rift_watchdog", timeoutTicks = 2000)
    public static void riftWatchdogReplacesAMissingBoss(GameTestHelper helper) {
        GameTestChecks.riftWatchdogReplacesAMissingBoss(helper, player(helper, "riftWatch"));
    }

    @GameTest(template = "empty", batch = "rift_win", timeoutTicks = 2000)
    public static void riftWinPaysOnePerPlayer(GameTestHelper helper) {
        GameTestChecks.riftWinPaysOnePerPlayer(helper, advancementPlayer(helper, "riftFirst"),
                advancementPlayer(helper, "riftDead"), advancementPlayer(helper, "riftWatcher"),
                player(helper, "riftLate"));
    }

    @GameTest(template = "empty", batch = "cleared_space", timeoutTicks = 200)
    public static void clearedSpaceStaysEmpty(GameTestHelper helper) {
        GameTestChecks.clearedSpaceStaysEmpty(helper);
    }

    @GameTest(template = "empty", batch = "diagon_range", timeoutTicks = 200)
    public static void diagonIgnoresDistantAttackers(GameTestHelper helper) {
        GameTestChecks.diagonIgnoresDistantAttackers(helper);
    }

    @GameTest(template = "empty", batch = "diagon_high", timeoutTicks = 200)
    public static void diagonLightningReachesHighTargets(GameTestHelper helper) {
        GameTestChecks.diagonLightningReachesHighTargets(helper);
    }

    @GameTest(template = "empty", batch = "rift_stored", timeoutTicks = 200)
    public static void riftOwedLootIsStoredFirst(GameTestHelper helper) {
        GameTestChecks.riftOwedLootIsStoredFirst(helper);
    }

    @GameTest(template = "empty", batch = "rift_peaceful", timeoutTicks = 2000)
    public static void riftDiagonWaitsOutPeaceful(GameTestHelper helper) {
        GameTestChecks.riftDiagonWaitsOutPeaceful(helper, player(helper, "riftPeaceful"));
    }

    @GameTest(template = "empty", batch = "rift_owed", timeoutTicks = 2000)
    public static void riftLootSurvivesStopsAndAbandonment(GameTestHelper helper) {
        GameTestChecks.riftLootSurvivesStopsAndAbandonment(helper, player(helper, "riftOwed"));
    }

    @GameTest(template = "empty", batch = "rift_no_boss", timeoutTicks = 2000)
    public static void riftWithoutABossIsNotActive(GameTestHelper helper) {
        GameTestChecks.riftWithoutABossIsNotActive(helper, () -> {
            Consumer<EntityJoinLevelEvent> refuse = event -> {
                if (event.getEntity() instanceof DiagonEntity
                        && event.getLevel() == helper.getLevel()) {
                    event.setCanceled(true);
                }
            };
            MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                    EntityJoinLevelEvent.class, refuse);
            return () -> MinecraftForge.EVENT_BUS.unregister(refuse);
        });
    }

    @GameTest(template = "empty")
    public static void diagonMobsHaveAttributes(GameTestHelper helper) {
        GameTestChecks.diagonMobsHaveAttributes(helper);
    }

    @GameTest(template = "empty")
    public static void diagonMobLootDrops(GameTestHelper helper) {
        GameTestChecks.diagonMobLootDrops(helper);
    }

    @GameTest(template = "empty")
    public static void esotericaBoltHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.esotericaBoltHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void esotericaDaggerHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.esotericaDaggerHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty")
    public static void lucubraLeapBitesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.lucubraLeapBitesOnlyAfterWindUp(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lucubraLatchHurtsAndTimesOut(GameTestHelper helper) {
        GameTestChecks.lucubraLatchHurtsAndTimesOut(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lucubraLatchBreaksWhenHit(GameTestHelper helper) {
        GameTestChecks.lucubraLatchBreaksWhenHit(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lucubraSwarmGivesAPause(GameTestHelper helper) {
        GameTestChecks.lucubraSwarmGivesAPause(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lucubraLatchBlockedByHelmetAndCreative(GameTestHelper helper) {
        GameTestChecks.lucubraLatchBlockedByHelmetAndCreative(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void lucubraLatchNeverSticks(GameTestHelper helper) {
        GameTestChecks.lucubraLatchNeverSticks(helper);
    }

    @GameTest(template = "empty")
    public static void esotericaDodgesBehindAttacker(GameTestHelper helper) {
        GameTestChecks.esotericaDodgesBehindAttacker(helper);
    }

    @GameTest(template = "empty")
    public static void esotericaDodgesProjectiles(GameTestHelper helper) {
        GameTestChecks.esotericaDodgesProjectiles(helper);
    }

    @GameTest(template = "empty")
    public static void esotericaDoesNotDodgeWithoutRoom(GameTestHelper helper) {
        GameTestChecks.esotericaDoesNotDodgeWithoutRoom(helper);
    }

    @GameTest(template = "empty")
    public static void staleRiftMobsRemoveThemselves(GameTestHelper helper) {
        GameTestChecks.staleRiftMobsRemoveThemselves(helper);
    }

    @GameTest(template = "empty")
    public static void riftMobsSpareEachOther(GameTestHelper helper) {
        GameTestChecks.riftMobsSpareEachOther(helper);
    }

    @GameTest(template = "empty", batch = "diagon_slam", timeoutTicks = 200)
    public static void diagonSlamHitsInFrontOnly(GameTestHelper helper) {
        GameTestChecks.diagonSlamHitsInFrontOnly(helper);
    }

    @GameTest(template = "empty", batch = "diagon_ring", timeoutTicks = 200)
    public static void diagonRingMissesAJumpAndAWall(GameTestHelper helper) {
        GameTestChecks.diagonRingMissesAJumpAndAWall(helper);
    }

    @GameTest(template = "empty", batch = "diagon_lightning", timeoutTicks = 200)
    public static void diagonLightningStaysOnItsMark(GameTestHelper helper) {
        GameTestChecks.diagonLightningStaysOnItsMark(helper);
    }

    @GameTest(template = "empty", batch = "diagon_wounded", timeoutTicks = 200)
    public static void diagonWoundedLightningIsWeaker(GameTestHelper helper) {
        GameTestChecks.diagonWoundedLightningIsWeaker(helper);
    }

    @GameTest(template = "empty", batch = "diagon_reflect", timeoutTicks = 200)
    public static void diagonAscalonSendsLightningBack(GameTestHelper helper) {
        GameTestChecks.diagonAscalonSendsLightningBack(helper);
    }

    @GameTest(template = "empty", batch = "diagon_shrines", timeoutTicks = 300)
    public static void diagonShrinesHealHim(GameTestHelper helper) {
        GameTestChecks.diagonShrinesHealHim(helper);
    }

    @GameTest(template = "empty", batch = "diagon_sever", timeoutTicks = 400)
    public static void diagonSeveredTentacleStaggersAndReturns(GameTestHelper helper) {
        GameTestChecks.diagonSeveredTentacleStaggersAndReturns(helper);
    }

    @GameTest(template = "empty", batch = "diagon_submerge", timeoutTicks = 400)
    public static void diagonTentaclesSubmergeAtTheChangeAndDeath(GameTestHelper helper) {
        GameTestChecks.diagonTentaclesSubmergeAtTheChangeAndDeath(helper);
    }

    @GameTest(template = "empty", batch = "diagon_rain", timeoutTicks = 300)
    public static void diagonAcidRainStopsAtARoof(GameTestHelper helper) {
        GameTestChecks.diagonAcidRainStopsAtARoof(helper);
    }

    @GameTest(template = "empty", batch = "diagon_blink", timeoutTicks = 200)
    public static void diagonBlinkShowsWhereItLands(GameTestHelper helper) {
        GameTestChecks.diagonBlinkShowsWhereItLands(helper);
    }

    @GameTest(template = "empty", batch = "diagon_waves", timeoutTicks = 300)
    public static void diagonWavesRespectTheCaps(GameTestHelper helper) {
        GameTestChecks.diagonWavesRespectTheCaps(helper);
    }

    @GameTest(template = "empty", batch = "diagon_spare", timeoutTicks = 400)
    public static void diagonAttacksSpareRiftMobsAndCreative(GameTestHelper helper) {
        GameTestChecks.diagonAttacksSpareRiftMobsAndCreative(helper);
    }

    @GameTest(template = "empty", batch = "diagon_reload_tentacles", timeoutTicks = 400)
    public static void diagonTakesHisTentaclesBackAfterAReload(GameTestHelper helper) {
        GameTestChecks.diagonTakesHisTentaclesBackAfterAReload(helper);
    }

    @GameTest(template = "empty", batch = "diagon_nobody", timeoutTicks = 400)
    public static void diagonGivesUpWithNobodyNear(GameTestHelper helper) {
        GameTestChecks.diagonGivesUpWithNobodyNear(helper);
    }

    @GameTest(template = "empty", batch = "diagon_attributes", timeoutTicks = 200)
    public static void diagonHasAttributes(GameTestHelper helper) {
        GameTestChecks.diagonHasAttributes(helper);
    }

    @GameTest(template = "empty", batch = "diagon_change", timeoutTicks = 200)
    public static void diagonChangesOnceAtHalfHealth(GameTestHelper helper) {
        GameTestChecks.diagonChangesOnceAtHalfHealth(helper);
    }

    @GameTest(template = "empty", batch = "diagon_parts", timeoutTicks = 200)
    public static void diagonHasPartsOnlyAsTheColossus(GameTestHelper helper) {
        GameTestChecks.diagonHasPartsOnlyAsTheColossus(helper);
    }

    @GameTest(template = "empty", batch = "diagon_head", timeoutTicks = 200)
    public static void diagonHeadTakesMore(GameTestHelper helper) {
        GameTestChecks.diagonHeadTakesMore(helper);
    }

    @GameTest(template = "empty", batch = "diagon_cap", timeoutTicks = 200)
    public static void diagonCapsOneHit(GameTestHelper helper) {
        GameTestChecks.diagonCapsOneHit(helper);
    }

    @GameTest(template = "empty", batch = "diagon_ascalon", timeoutTicks = 200)
    public static void diagonFeelsAscalon(GameTestHelper helper) {
        GameTestChecks.diagonFeelsAscalon(helper);
    }

    @GameTest(template = "empty", batch = "diagon_rift", timeoutTicks = 200)
    public static void riftMobsCannotHurtDiagon(GameTestHelper helper) {
        GameTestChecks.riftMobsCannotHurtDiagon(helper);
    }

    @GameTest(template = "empty", batch = "diagon_changing", timeoutTicks = 200)
    public static void diagonCannotBeHurtWhileChanging(GameTestHelper helper) {
        GameTestChecks.diagonCannotBeHurtWhileChanging(helper);
    }

    @GameTest(template = "empty", batch = "diagon_reload_change", timeoutTicks = 200)
    public static void diagonFinishesTheChangeAfterAReload(GameTestHelper helper) {
        GameTestChecks.diagonFinishesTheChangeAfterAReload(helper);
    }

    @GameTest(template = "empty", batch = "diagon_reload_death", timeoutTicks = 300)
    public static void diagonFinishesDyingAfterAReload(GameTestHelper helper) {
        GameTestChecks.diagonFinishesDyingAfterAReload(helper);
    }

    @GameTest(template = "empty", batch = "diagon_arrow", timeoutTicks = 200)
    public static void arrowAtTheEdgeOfDiagonHits(GameTestHelper helper) {
        GameTestChecks.arrowAtTheEdgeOfDiagonHits(helper);
    }

    @GameTest(template = "empty", batch = "diagon_attacks", timeoutTicks = 200)
    public static void diagonRefusesTheOtherShapesAttacks(GameTestHelper helper) {
        GameTestChecks.diagonRefusesTheOtherShapesAttacks(helper);
    }

    @GameTest(template = "empty", batch = "diagon_glide", timeoutTicks = 260)
    public static void diagonGlidesWithoutLeavingThePlatform(GameTestHelper helper) {
        GameTestChecks.diagonGlidesWithoutLeavingThePlatform(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_parts", timeoutTicks = 200)
    public static void tentaclePartsPassDamageOnOnce(GameTestHelper helper) {
        GameTestChecks.tentaclePartsPassDamageOnOnce(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_sword", timeoutTicks = 200)
    public static void swordHitOnPartWorksLikeAHitOnTheMob(GameTestHelper helper) {
        GameTestChecks.swordHitOnPartWorksLikeAHitOnTheMob(helper, player(helper, "tentacleSword"));
    }

    @GameTest(template = "empty", batch = "tentacle_shots", timeoutTicks = 200)
    public static void shotsOnPartsHurtTheOwner(GameTestHelper helper) {
        GameTestChecks.shotsOnPartsHurtTheOwner(helper, player(helper, "tentacleShots"));
    }

    @GameTest(template = "empty", batch = "tentacle_removal", timeoutTicks = 200)
    public static void partsGoWithTheirOwner(GameTestHelper helper) {
        GameTestChecks.partsGoWithTheirOwner(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_emerge", timeoutTicks = 200)
    public static void tentacleCannotBeHurtAsItBreaksOut(GameTestHelper helper) {
        GameTestChecks.tentacleCannotBeHurtAsItBreaksOut(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_slam", timeoutTicks = 200)
    public static void tentacleSlamHitsOnlyItsStrip(GameTestHelper helper) {
        GameTestChecks.tentacleSlamHitsOnlyItsStrip(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_stuck", timeoutTicks = 200)
    public static void stuckTentacleLiesInItsStripAndTakesMore(GameTestHelper helper) {
        GameTestChecks.stuckTentacleLiesInItsStripAndTakesMore(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_sever", timeoutTicks = 200)
    public static void tentacleSubmergesOrIsSevered(GameTestHelper helper) {
        GameTestChecks.tentacleSubmergesOrIsSevered(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_lone", timeoutTicks = 200)
    public static void loneTentaclePicksAPlayer(GameTestHelper helper) {
        GameTestChecks.loneTentaclePicksAPlayer(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_beam", timeoutTicks = 200)
    public static void beamHitsATentaclePart(GameTestHelper helper) {
        GameTestChecks.beamHitsATentaclePart(helper, player(helper, "beamHitsATentaclePart"));
    }

    @GameTest(template = "empty", batch = "tentacle_area", timeoutTicks = 200)
    public static void areaPowersReachTheTipOfAStuckTentacle(GameTestHelper helper) {
        GameTestChecks.areaPowersReachTheTipOfAStuckTentacle(helper,
                player(helper, "areaPowersReachTheTipOfAStuckTentacle"));
    }

    @GameTest(template = "empty", batch = "tentacle_shield", timeoutTicks = 200)
    public static void raisedShieldStopsATentacleSlam(GameTestHelper helper) {
        GameTestChecks.raisedShieldStopsATentacleSlam(helper);
    }

    @GameTest(template = "empty", batch = "tentacle_portal", timeoutTicks = 200)
    public static void nullVoidPortalLeavesATentacleAlone(GameTestHelper helper) {
        GameTestChecks.nullVoidPortalLeavesATentacleAlone(helper);
    }

    @GameTest(template = "empty")
    public static void heartShrineStaysPutAndDies(GameTestHelper helper) {
        GameTestChecks.heartShrineStaysPutAndDies(helper);
    }

    @GameTest(template = "empty")
    public static void missionsShipped(GameTestHelper helper) {
        MissionTestChecks.missionsShipped(helper);
    }

    @GameTest(template = "empty")
    public static void missionsBrokenFileIsSkipped(GameTestHelper helper) {
        MissionTestChecks.missionsBrokenFileIsSkipped(helper);
    }

    @GameTest(template = "empty")
    public static void missionKill(GameTestHelper helper) {
        MissionTestChecks.missionKill(helper);
    }

    @GameTest(template = "empty")
    public static void missionBanish(GameTestHelper helper) {
        MissionTestChecks.missionBanish(helper);
    }

    @GameTest(template = "empty")
    public static void missionCollect(GameTestHelper helper) {
        MissionTestChecks.missionCollect(helper);
    }

    @GameTest(template = "empty")
    public static void missionPrisonBlock(GameTestHelper helper) {
        MissionTestChecks.missionPrisonBlock(helper);
    }

    @GameTest(template = "empty")
    public static void missionTransformKill(GameTestHelper helper) {
        MissionTestChecks.missionTransformKill(helper);
    }

    @GameTest(template = "empty", batch = "mission_visit")
    public static void missionVisit(GameTestHelper helper) {
        MissionTestChecks.missionVisit(helper);
    }

    @GameTest(template = "empty", batch = "mission_visit_rift")
    public static void missionVisitDimension(GameTestHelper helper) {
        MissionTestChecks.missionVisitDimension(helper);
    }

    @GameTest(template = "empty")
    public static void missionRewardsOnlyOnce(GameTestHelper helper) {
        MissionTestChecks.missionRewardsOnlyOnce(helper);
    }

    @GameTest(template = "empty")
    public static void missionFullInventoryDrops(GameTestHelper helper) {
        MissionTestChecks.missionFullInventoryDrops(helper);
    }

    @GameTest(template = "empty")
    public static void missionLimitOfThree(GameTestHelper helper) {
        MissionTestChecks.missionLimitOfThree(helper);
    }

    @GameTest(template = "empty")
    public static void missionRequirementsAndCooldown(GameTestHelper helper) {
        MissionTestChecks.missionRequirementsAndCooldown(helper);
    }

    @GameTest(template = "empty")
    public static void missionSaveAndLoad(GameTestHelper helper) {
        MissionTestChecks.missionSaveAndLoad(helper);
    }

    @GameTest(template = "empty")
    public static void missionAwayFromPlumber(GameTestHelper helper) {
        MissionTestChecks.missionAwayFromPlumber(helper);
    }

    @GameTest(template = "empty")
    public static void missionSharedAndFakeKills(GameTestHelper helper) {
        MissionTestChecks.missionSharedAndFakeKills(helper,
                player(helper, "missionSharedAndFakeKills"));
    }

    @GameTest(template = "empty")
    public static void plumberKeepsOutOfTrouble(GameTestHelper helper) {
        MissionTestChecks.plumberKeepsOutOfTrouble(helper);
    }

    @GameTest(template = "empty", batch = "plumber_post", timeoutTicks = 300)
    public static void plumberStaysNearPost(GameTestHelper helper) {
        MissionTestChecks.plumberStaysNearPost(helper);
    }

    @GameTest(template = "empty", batch = "plumber_outpost", timeoutTicks = 200)
    public static void plumberOutpostHasOnePlumber(GameTestHelper helper) {
        MissionTestChecks.plumberOutpostHasOnePlumber(helper);
    }

    @GameTest(template = "empty")
    public static void missionHelperSharesOwnMissions(GameTestHelper helper) {
        MissionTestChecks.missionHelperSharesOwnMissions(helper);
    }

    @GameTest(template = "empty", batch = "mission_reload")
    public static void missionReloadClearsSelection(GameTestHelper helper) {
        MissionTestChecks.missionReloadClearsSelection(helper);
    }

    @GameTest(template = "empty")
    public static void missionBadgeCannotDrop(GameTestHelper helper) {
        MissionTestChecks.missionBadgeCannotDrop(helper);
    }

    @GameTest(template = "empty", batch = "mission_reload")
    public static void missionChangedObjectiveStartsAgain(GameTestHelper helper) {
        MissionTestChecks.missionChangedObjectiveStartsAgain(helper);
    }

    @GameTest(template = "empty", batch = "mission_reload")
    public static void missionExactItemsBeforeTags(GameTestHelper helper) {
        MissionTestChecks.missionExactItemsBeforeTags(helper);
    }

    @GameTest(template = "empty")
    public static void missionDeadPlayerRefused(GameTestHelper helper) {
        MissionTestChecks.missionDeadPlayerRefused(helper);
    }

    @GameTest(template = "empty", batch = "plumber_outpost_second", timeoutTicks = 200)
    public static void plumberSecondChestBringsNoPlumber(GameTestHelper helper) {
        MissionTestChecks.plumberSecondChestBringsNoPlumber(helper);
    }

    @GameTest(template = "empty")
    public static void plumberIgnoresOtherChests(GameTestHelper helper) {
        MissionTestChecks.plumberIgnoresOtherChests(helper);
    }

    @GameTest(template = "empty")
    public static void plumberDataCoreLoot(GameTestHelper helper) {
        MissionTestChecks.plumberDataCoreLoot(helper);
    }

    @GameTest(template = "empty", batch = "second_flame")
    public static void flameJetBurnsWhatIsAhead(GameTestHelper helper) {
        SecondPowerTestChecks.flameJetBurnsWhatIsAhead(helper, player(helper, "flameJetBurnsWha"));
    }

    @GameTest(template = "empty", batch = "second_flame_end")
    public static void flameJetEndsWithTheFormAndInWater(GameTestHelper helper) {
        SecondPowerTestChecks.flameJetEndsWithTheFormAndInWater(helper,
                player(helper, "flameJetEndsWith"));
    }

    @GameTest(template = "empty", batch = "second_sweep")
    public static void tailSweepHitsAllRound(GameTestHelper helper) {
        SecondPowerTestChecks.tailSweepHitsAllRound(helper, player(helper, "tailSweepHitsAll"));
    }

    @GameTest(template = "empty", batch = "second_stomp")
    public static void stompThrowsWhatStandsNear(GameTestHelper helper) {
        SecondPowerTestChecks.stompThrowsWhatStandsNear(helper, player(helper, "stompThrowsWhatS"));
    }

    @GameTest(template = "empty", batch = "second_ice")
    public static void iceBeamFreezesAndPutsOutFire(GameTestHelper helper) {
        SecondPowerTestChecks.iceBeamFreezesAndPutsOutFire(helper,
                player(helper, "iceBeamFreezesAn"));
    }

    @GameTest(template = "empty", batch = "second_seeds")
    public static void seedBombsBurstWithoutBreaking(GameTestHelper helper) {
        SecondPowerTestChecks.seedBombsBurstWithoutBreaking(helper,
                player(helper, "seedBombsBurstWi"));
    }

    @GameTest(template = "empty", batch = "second_seeds_lost", timeoutTicks = 200)
    public static void seedBombsThatNeverLandVanish(GameTestHelper helper) {
        SecondPowerTestChecks.seedBombsThatNeverLandVanish(helper,
                player(helper, "seedBombsThatNev"));
    }

    @GameTest(template = "empty", batch = "second_tornado")
    public static void tornadoSpinSweepsAndThrows(GameTestHelper helper) {
        SecondPowerTestChecks.tornadoSpinSweepsAndThrows(helper,
                player(helper, "tornadoSpinSweep"));
    }

    @GameTest(template = "empty", batch = "second_tornado_end")
    public static void tornadoSpinLeavesNothingBehind(GameTestHelper helper) {
        SecondPowerTestChecks.tornadoSpinLeavesNothingBehind(helper,
                player(helper, "tornadoSpinLeave"));
    }

    @GameTest(template = "empty", batch = "second_unshakable")
    public static void unshakableMobsOnlyTakeDamage(GameTestHelper helper) {
        SecondPowerTestChecks.unshakableMobsOnlyTakeDamage(helper,
                player(helper, "unshakableMobsOn"));
    }

    @GameTest(template = "empty", batch = "second_leap")
    public static void leapLandsOnce(GameTestHelper helper) {
        SecondPowerTestChecks.leapLandsOnce(helper, player(helper, "leapLander"));
    }

    @GameTest(template = "empty", batch = "second_leap_end")
    public static void leapEndsCleanly(GameTestHelper helper) {
        SecondPowerTestChecks.leapEndsCleanly(helper, player(helper, "leapEnder"));
    }

    @GameTest(template = "empty", batch = "second_dive")
    public static void diveBurstsOnWhatItMeets(GameTestHelper helper) {
        SecondPowerTestChecks.diveBurstsOnWhatItMeets(helper, player(helper, "diveBurster"));
    }

    @GameTest(template = "empty", batch = "second_dive_wall")
    public static void diveStopsAtWallsAndRunsOut(GameTestHelper helper) {
        SecondPowerTestChecks.diveStopsAtWallsAndRunsOut(helper, player(helper, "diveWaller"));
    }

    @GameTest(template = "empty", batch = "second_shell")
    public static void shellGuardTakesLittleAndThrowsBack(GameTestHelper helper) {
        SecondPowerTestChecks.shellGuardTakesLittleAndThrowsBack(helper);
    }

    @GameTest(template = "empty", batch = "second_shell_open")
    public static void shellGuardOpensAndRolls(GameTestHelper helper) {
        SecondPowerTestChecks.shellGuardOpensAndRolls(helper);
    }

    @GameTest(template = "empty", batch = "second_climb")
    public static void climbAndHideLosesMobs(GameTestHelper helper) {
        SecondPowerTestChecks.climbAndHideLosesMobs(helper, player(helper, "climbHider"));
    }

    @GameTest(template = "empty", batch = "second_slip")
    public static void slipPastLetsHitsThrough(GameTestHelper helper) {
        SecondPowerTestChecks.slipPastLetsHitsThrough(helper);
    }

    @GameTest(template = "empty", batch = "second_magnet")
    public static void magneticPullBringsMetal(GameTestHelper helper) {
        SecondPowerTestChecks.magneticPullBringsMetal(helper, player(helper, "magnetPuller"));
    }

    @GameTest(template = "empty", batch = "second_client")
    public static void runningPowerReachesTheClient(GameTestHelper helper) {
        SecondPowerTestChecks.runningPowerReachesTheClient(helper, player(helper, "clientWatcher"),
                snapshot -> {
                    var buffer = new FriendlyByteBuf(Unpooled.buffer());
                    OmnitrixNetwork.encode(snapshot, buffer);
                    return OmnitrixNetwork.decode(buffer);
                });
    }

    @GameTest(template = "empty", batch = "second_wired")
    public static void everySecondPowerIsWired(GameTestHelper helper) {
        SecondPowerTestChecks.everySecondPowerIsWired(helper, player(helper, "everySecondPower"));
    }

    @GameTest(template = "empty", batch = "second_scan")
    public static void scanningDoesNotAgeAPower(GameTestHelper helper) {
        SecondPowerTestChecks.scanningDoesNotAgeAPower(helper, player(helper, "scanningDoesNotA"));
    }

    @GameTest(template = "empty", batch = "second_heavy")
    public static void heavyMobsKeepTheirOwnMotion(GameTestHelper helper) {
        SecondPowerTestChecks.heavyMobsKeepTheirOwnMotion(helper,
                player(helper, "heavyMobsKeepThe"));
    }

    @GameTest(template = "empty", batch = "second_ends_itself")
    public static void aHitThatEndsAPowerStopsIt(GameTestHelper helper) {
        SecondPowerTestChecks.aHitThatEndsAPowerStopsIt(helper, player(helper, "aHitThatEndsAPow"));
    }

    @GameTest(template = "empty", batch = "second_wide")
    public static void wideMobsAreReachedByTheirEdge(GameTestHelper helper) {
        SecondPowerTestChecks.wideMobsAreReachedByTheirEdge(helper,
                player(helper, "wideMobsAreReach"));
    }

    @GameTest(template = "empty", batch = "second_fail_safe")
    public static void failSafeEndsARunningPower(GameTestHelper helper) {
        SecondPowerTestChecks.failSafeEndsARunningPower(helper, player(helper, "failSafeEndsARun"));
    }

    @GameTest(template = "empty", batch = "second_wall", timeoutTicks = 400)
    public static void crystalWallStandsAndCrumbles(GameTestHelper helper) {
        SecondPowerTestChecks.crystalWallStandsAndCrumbles(helper, player(helper, "wallRaiser"));
    }

    @GameTest(template = "empty", batch = "second_wall_room")
    public static void crystalWallNeedsRoom(GameTestHelper helper) {
        SecondPowerTestChecks.crystalWallNeedsRoom(helper, player(helper, "wallRoom"));
    }

    @GameTest(template = "empty", batch = "second_scent")
    public static void scentTrackShowsWhatIsNear(GameTestHelper helper) {
        SecondPowerTestChecks.scentTrackShowsWhatIsNear(helper);
    }

    @GameTest(template = "empty", batch = "second_scare", timeoutTicks = 300)
    public static void scareSendsMobsRunning(GameTestHelper helper) {
        SecondPowerTestChecks.scareSendsMobsRunning(helper, player(helper, "scareCaster"));
    }

    @GameTest(template = "empty", batch = "second_scare_players")
    public static void scareDarkensOtherPlayers(GameTestHelper helper) {
        SecondPowerTestChecks.scareDarkensOtherPlayers(helper);
    }

    @GameTest(template = "empty", batch = "second_drone", timeoutTicks = 400)
    public static void takeOverTurnsADrone(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverTurnsADrone(helper);
    }

    @GameTest(template = "empty", batch = "second_golem", timeoutTicks = 400)
    public static void takeOverTurnsAGolem(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverTurnsAGolem(helper);
    }

    @GameTest(template = "empty", batch = "second_take_refused")
    public static void takeOverRefusesOtherThings(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverRefusesOtherThings(helper, player(helper, "takeRefused"));
    }

    @GameTest(template = "empty", batch = "second_furnace")
    public static void takeOverFinishesAFurnace(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverFinishesAFurnace(helper, player(helper, "furnaceTaker"));
    }

    @GameTest(template = "empty", batch = "second_recall")
    public static void recallTakesTheClonesBack(GameTestHelper helper) {
        SecondPowerTestChecks.recallTakesTheClonesBack(helper, player(helper, "cloneRecaller"));
    }

    @GameTest(template = "empty", batch = "second_shot", timeoutTicks = 200)
    public static void aShotWhileHiddenGivesHimAway(GameTestHelper helper) {
        SecondPowerTestChecks.aShotWhileHiddenGivesHimAway(helper, player(helper, "shotGiver"));
    }

    private static ServerPlayer player(GameTestHelper helper, String name) {
        return FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
    }

    @GameTest(template = "empty", batch = "second_wall_soil")
    public static void crystalWallSparesSoil(GameTestHelper helper) {
        SecondPowerTestChecks.crystalWallSparesSoil(helper, player(helper, "crystalSoil"));
    }

    @GameTest(template = "empty", batch = "second_golem_grudge")
    public static void takeOverDropsAnOldGrudge(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverDropsAnOldGrudge(helper);
    }

    @GameTest(template = "empty", batch = "second_scare_grudge")
    public static void scareKeepsNoGrudge(GameTestHelper helper) {
        SecondPowerTestChecks.scareKeepsNoGrudge(helper);
    }

    @GameTest(template = "empty", batch = "second_lent_effects")
    public static void powersTakeBackOnlyTheirOwn(GameTestHelper helper) {
        SecondPowerTestChecks.powersTakeBackOnlyTheirOwn(helper);
    }

    @GameTest(template = "empty", batch = "rv_needs_room_to_be_placed")
    public static void rustbucketNeedsRoomToBePlaced(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketNeedsRoomToBePlaced(helper);
    }

    @GameTest(template = "empty", batch = "rv_parts_follow_and_forward")
    public static void rustbucketPartsFollowAndForward(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPartsFollowAndForward(helper);
    }

    @GameTest(template = "empty", batch = "rv_blast_counts_once")
    public static void rustbucketBlastCountsOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBlastCountsOnce(helper);
    }

    @GameTest(template = "empty", batch = "rv_becomes_a_wreck")
    public static void rustbucketBecomesAWreck(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBecomesAWreck(helper);
    }

    @GameTest(template = "empty", batch = "rv_saves_everything")
    public static void rustbucketSavesEverything(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSavesEverything(helper);
    }

    @GameTest(template = "empty", batch = "rv_owner_rules")
    public static void rustbucketOwnerRules(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketOwnerRules(helper);
    }

    @GameTest(template = "empty", batch = "rv_packs_only_when_empty")
    public static void rustbucketPacksOnlyWhenEmpty(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPacksOnlyWhenEmpty(helper);
    }

    @GameTest(template = "empty", batch = "rv_packs_once")
    public static void rustbucketPacksOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPacksOnce(helper);
    }

    @GameTest(template = "empty", batch = "rv_ignores_hoppers")
    public static void rustbucketIgnoresHoppers(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIgnoresHoppers(helper);
    }

    @GameTest(template = "empty", batch = "rv_returns_from_the_void")
    public static void rustbucketReturnsFromTheVoid(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketReturnsFromTheVoid(helper);
    }

    @GameTest(template = "empty", batch = "rv_rests_across_a_gap")
    public static void rustbucketRestsAcrossAGap(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketRestsAcrossAGap(helper);
    }

    @GameTest(template = "empty", batch = "rv_leaves_no_parts")
    public static void rustbucketLeavesNoParts(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketLeavesNoParts(helper);
    }

    @GameTest(template = "empty", batch = "rv_ignores_fishing_rods")
    public static void rustbucketIgnoresFishingRods(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIgnoresFishingRods(helper);
    }

    @GameTest(template = "empty", batch = "rv_ignores_blasts")
    public static void rustbucketIgnoresBlasts(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIgnoresBlasts(helper);
    }

    @GameTest(template = "empty", batch = "rv_ignores_water")
    public static void rustbucketIgnoresWater(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIgnoresWater(helper);
    }

    @GameTest(template = "empty", batch = "rv_boxes_match_the_client")
    public static void rustbucketBoxesMatchTheClient(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBoxesMatchTheClient(helper);
    }

    @GameTest(template = "empty", batch = "rv_pierced_counts_once")
    public static void rustbucketPiercedCountsOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPiercedCountsOnce(helper);
    }

    @GameTest(template = "empty", batch = "rv_forgets_another_dimension")
    public static void rustbucketForgetsAnotherDimension(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketForgetsAnotherDimension(helper);
    }

    @GameTest(template = "empty", batch = "rv_only_operators_bypass")
    public static void rustbucketOnlyOperatorsBypass(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketOnlyOperatorsBypass(helper);
    }

    @GameTest(template = "empty", batch = "rv_packs_when_weak")
    public static void rustbucketPacksWhenWeak(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPacksWhenWeak(helper);
    }

    @GameTest(template = "empty", batch = "rv_shares_storage")
    public static void rustbucketSharesStorage(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSharesStorage(helper);
    }

    @GameTest(template = "empty", batch = "rv_seats_every_form")
    public static void rustbucketSeatsEveryForm(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSeatsEveryForm(helper);
    }

    @GameTest(template = "empty", batch = "rv_ejects_a_giant")
    public static void rustbucketEjectsAGiant(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketEjectsAGiant(helper);
    }

    @GameTest(template = "empty", batch = "rv_keeps_rider_through_timeout")
    public static void rustbucketKeepsRiderThroughTimeout(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsRiderThroughTimeout(helper);
    }

    @GameTest(template = "empty", batch = "rv_exits_to_the_free_side")
    public static void rustbucketExitsToTheFreeSide(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketExitsToTheFreeSide(helper);
    }

    @GameTest(template = "empty", batch = "rv_shields_riders")
    public static void rustbucketShieldsRiders(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketShieldsRiders(helper);
    }

    @GameTest(template = "empty", batch = "rv_owner_takes_the_wheel")
    public static void rustbucketOwnerTakesTheWheel(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketOwnerTakesTheWheel(helper);
    }

    @GameTest(template = "empty", batch = "rv_stays_when_rider_leaves")
    public static void rustbucketStaysWhenRiderLeaves(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStaysWhenRiderLeaves(helper);
    }

    @GameTest(template = "empty", batch = "rv_reaches_its_speeds")
    public static void rustbucketReachesItsSpeeds(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketReachesItsSpeeds(helper);
    }

    @GameTest(template = "empty", batch = "rv_climbs_one_block")
    public static void rustbucketClimbsOneBlockNotTwo(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketClimbsOneBlockNotTwo(helper);
    }

    @GameTest(template = "empty", batch = "rv_nose_stops_at_a_wall")
    public static void rustbucketNoseStopsAtAWall(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketNoseStopsAtAWall(helper);
    }

    @GameTest(template = "empty", batch = "rv_wont_turn_into_a_wall")
    public static void rustbucketWontTurnIntoAWall(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWontTurnIntoAWall(helper);
    }

    @GameTest(template = "empty", batch = "rv_bridges_a_gap")
    public static void rustbucketBridgesAGap(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBridgesAGap(helper);
    }

    @GameTest(template = "empty", batch = "rv_server_accepts_driving")
    public static void rustbucketServerAcceptsDriving(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketServerAcceptsDriving(helper);
    }

    @GameTest(template = "empty", batch = "rv_server_rejects_speeding")
    public static void rustbucketServerRejectsSpeeding(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketServerRejectsSpeeding(helper);
    }

    @GameTest(template = "empty", batch = "rv_guest_cannot_move_it")
    public static void rustbucketGuestCannotMoveIt(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketGuestCannotMoveIt(helper);
    }

    @GameTest(template = "empty", batch = "rv_hands_over_at_speed")
    public static void rustbucketHandsOverAtSpeed(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketHandsOverAtSpeed(helper);
    }

    @GameTest(template = "empty", batch = "rv_wreck_cannot_be_driven")
    public static void rustbucketWreckCannotBeDriven(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWreckCannotBeDriven(helper);
    }

    @GameTest(template = "empty", batch = "rv_shoves_living_things")
    public static void rustbucketShovesLivingThings(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketShovesLivingThings(helper);
    }

    @GameTest(template = "empty", batch = "rv_blast_moves_no_driver")
    public static void rustbucketBlastMovesNoDriver(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBlastMovesNoDriver(helper);
    }

    @GameTest(template = "empty", batch = "rv_sprint_drains_energy")
    public static void rustbucketSprintDrainsEnergy(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSprintDrainsEnergy(helper);
    }

    @GameTest(template = "empty", batch = "rv_carries_no_mobs")
    public static void rustbucketCarriesNoMobs(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCarriesNoMobs(helper);
    }

    @GameTest(template = "empty", batch = "rv_wont_pack_a_rider")
    public static void rustbucketWontPackARider(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWontPackARider(helper);
    }

    @GameTest(template = "empty", batch = "rv_outlives_its_rider")
    public static void rustbucketOutlivesItsRider(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketOutlivesItsRider(helper);
    }

    @GameTest(template = "empty", batch = "rv_blast_over_riders")
    public static void rustbucketBlastOverRidersCountsOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBlastOverRidersCountsOnce(helper);
    }

    @GameTest(template = "empty", batch = "rv_wreck_shields_nobody")
    public static void rustbucketWreckShieldsNobody(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWreckShieldsNobody(helper);
    }

    @GameTest(template = "empty", batch = "rv_ends_and_refuses_powers")
    public static void rustbucketEndsAndRefusesPowers(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketEndsAndRefusesPowers(helper);
    }

    @GameTest(template = "empty", batch = "rv_guest_cannot_open_storage")
    public static void rustbucketGuestCannotOpenStorage(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketGuestCannotOpenStorage(helper);
    }

    @GameTest(template = "empty", batch = "rv_riders_shoot_out")
    public static void rustbucketRidersShootOut(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketRidersShootOut(helper);
    }

    @GameTest(template = "empty", batch = "rv_low_ceiling")
    public static void rustbucketExitsUnderALowCeiling(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketExitsUnderALowCeiling(helper);
    }

    @GameTest(template = "empty", batch = "rv_boxed_in")
    public static void rustbucketExitsWhenBoxedIn(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketExitsWhenBoxedIn(helper);
    }

    @GameTest(template = "empty", batch = "rv_roof_over_nothing")
    public static void rustbucketExitsToTheRoofOverNothing(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketExitsToTheRoofOverNothing(helper);
    }

    @GameTest(template = "empty", batch = "rv_paced_blows")
    public static void rustbucketPacesRedirectedBlows(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPacesRedirectedBlows(helper);
    }

    @GameTest(template = "empty", batch = "rv_wrecking_blast")
    public static void rustbucketShieldsThroughItsWreckingBlast(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketShieldsThroughItsWreckingBlast(helper);
    }

    @GameTest(template = "empty", batch = "rv_forbidden_hit")
    public static void rustbucketIsNotChargedForAForbiddenHit(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIsNotChargedForAForbiddenHit(helper);
    }

    @GameTest(template = "empty", batch = "rv_guests_out_when_locked")
    public static void rustbucketPutsGuestsOutWhenLocked(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPutsGuestsOutWhenLocked(helper);
    }

    @GameTest(template = "empty", batch = "rv_room_for_owner")
    public static void rustbucketMakesRoomForTheOwner(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketMakesRoomForTheOwner(helper);
    }

    @GameTest(template = "empty", batch = "rv_rider_fire")
    public static void rustbucketKeepsRidersFromCatchingFire(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsRidersFromCatchingFire(helper);
    }

    @GameTest(template = "empty", batch = "rv_server_stopping")
    public static void rustbucketEmptiesBeforeTheServerStops(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketEmptiesBeforeTheServerStops(helper);
    }

    @GameTest(template = "empty", batch = "rv_following_heading")
    public static void rustbucketKeepsItsHeadingWhenFollowing(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsItsHeadingWhenFollowing(helper);
    }

    @GameTest(template = "empty", batch = "rv_slow_server")
    public static void rustbucketKeepsUpWithASlowServer(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsUpWithASlowServer(helper);
    }

    @GameTest(template = "empty", batch = "rv_takes_the_wheel")
    public static void rustbucketTakesTheWheelWhereItIs(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketTakesTheWheelWhereItIs(helper);
    }

    @GameTest(template = "empty", batch = "rv_falls_without_a_kick")
    public static void rustbucketFallsWithoutAKick(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketFallsWithoutAKick(helper);
    }

    @GameTest(template = "empty", batch = "rv_hovering")
    public static void rustbucketStillFloatsWhenHovering(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStillFloatsWhenHovering(helper);
    }

    @GameTest(template = "empty", batch = "rv_on_a_vehicle")
    public static void rustbucketStandsOnAVehicle(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStandsOnAVehicle(helper);
    }

    @GameTest(template = "empty", batch = "rv_driven_ground")
    public static void rustbucketReturnsToDrivenGround(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketReturnsToDrivenGround(helper);
    }

    @GameTest(template = "empty", batch = "rv_unloaded_ground", timeoutTicks = 4000)
    public static void rustbucketReturnsToUnloadedGround(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketReturnsToUnloadedGround(helper);
    }

    @GameTest(template = "empty", batch = "rv_through_blocks")
    public static void rustbucketRefusesClaimsThroughBlocks(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketRefusesClaimsThroughBlocks(helper);
    }

    @GameTest(template = "empty", batch = "rv_climb_air")
    public static void rustbucketCannotClimbAir(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCannotClimbAir(helper);
    }

    @GameTest(template = "empty", batch = "rv_left_in_mid_air")
    public static void rustbucketFallsWhenLeftInMidAir(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketFallsWhenLeftInMidAir(helper);
    }

    @GameTest(template = "empty", batch = "rv_against_a_ledge")
    public static void rustbucketLandsAgainstALedge(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketLandsAgainstALedge(helper);
    }

    @GameTest(template = "empty", batch = "rv_seats_turn")
    public static void rustbucketSeatsTurnSmoothly(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSeatsTurnSmoothly(helper);
    }

    @GameTest(template = "empty", batch = "rv_pvp_off")
    public static void rustbucketSparesPlayersWithPvpOff(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSparesPlayersWithPvpOff(helper);
    }

    @GameTest(template = "empty", batch = "rv_floats")
    public static void rustbucketFloatsAndCrawls(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketFloatsAndCrawls(helper);
    }

    @GameTest(template = "empty", batch = "rv_surfaces")
    public static void rustbucketSurfacesFromBelow(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSurfacesFromBelow(helper);
    }

    @GameTest(template = "empty", batch = "rv_bank")
    public static void rustbucketDrivesOutUpABank(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketDrivesOutUpABank(helper);
    }

    @GameTest(template = "empty", batch = "rv_lava")
    public static void rustbucketBurnsInLava(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBurnsInLava(helper);
    }

    @GameTest(template = "empty", batch = "rv_falls")
    public static void rustbucketFallsHurtIt(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketFallsHurtIt(helper);
    }

    @GameTest(template = "empty", batch = "rv_driven_falls")
    public static void rustbucketDrivenFallsCountOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketDrivenFallsCountOnce(helper);
    }

    @GameTest(template = "empty", batch = "rv_steps")
    public static void rustbucketGoesDownStepsUnhurt(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketGoesDownStepsUnhurt(helper);
    }

    @GameTest(template = "empty", batch = "rv_swim_up")
    public static void rustbucketCannotSwimIntoTheAir(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCannotSwimIntoTheAir(helper);
    }

    @GameTest(template = "empty", batch = "rv_missing_chunks")
    public static void rustbucketHoldsAtMissingChunks(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketHoldsAtMissingChunks(helper);
    }

    @GameTest(template = "empty", batch = "rv_border")
    public static void rustbucketStopsAtTheBorder(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStopsAtTheBorder(helper);
    }

    @GameTest(template = "empty", batch = "rv_portals")
    public static void rustbucketStaysWholeInPortals(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStaysWholeInPortals(helper);
    }

    @GameTest(template = "empty", batch = "rv_odd_blocks")
    public static void rustbucketIsNotTrappedByOddBlocks(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIsNotTrappedByOddBlocks(helper);
    }

    @GameTest(template = "empty", batch = "rv_bushes")
    public static void rustbucketKeepsBushesOffItsRiders(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsBushesOffItsRiders(helper);
    }

    @GameTest(template = "empty", batch = "rv_freezing")
    public static void rustbucketKeepsItsRidersFromFreezing(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsItsRidersFromFreezing(helper);
    }

    @GameTest(template = "empty", batch = "rv_lava_crossing")
    public static void rustbucketCarriesRidersThroughLava(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCarriesRidersThroughLava(helper);
    }

    @GameTest(template = "empty", batch = "rv_fire_rule")
    public static void rustbucketPutsOutFireThatDoesNoDamage(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPutsOutFireThatDoesNoDamage(helper);
    }

    @GameTest(template = "empty", batch = "rv_lava_reload")
    public static void rustbucketWaitsBetweenLavaHitsAcrossAReload(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWaitsBetweenLavaHitsAcrossAReload(helper);
    }

    @GameTest(template = "empty", batch = "rv_lily_pads")
    public static void rustbucketBreaksLilyPads(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBreaksLilyPads(helper);
    }

    @GameTest(template = "empty", batch = "rv_crash")
    public static void rustbucketWrecksOnLandingUnderItsDriver(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWrecksOnLandingUnderItsDriver(helper);
    }

    @GameTest(template = "empty", batch = "rv_refused_landing")
    public static void rustbucketTakesBackARefusedLanding(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketTakesBackARefusedLanding(helper);
    }

    @GameTest(template = "empty", batch = "rv_out_afloat")
    public static void rustbucketLetsItsDriverOutAfloat(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketLetsItsDriverOutAfloat(helper);
    }

    @GameTest(template = "empty", batch = "rv_burst")
    public static void rustbucketSurfacesThroughABurstOfPackets(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSurfacesThroughABurstOfPackets(helper);
    }

    @GameTest(template = "empty", batch = "rv_cliff")
    public static void rustbucketClimbsNoCliffFromBelow(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketClimbsNoCliffFromBelow(helper);
    }

    @GameTest(template = "empty", batch = "rv_rests_afloat")
    public static void rustbucketRestsAfloat(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketRestsAfloat(helper);
    }

    @GameTest(template = "empty", batch = "rv_crawl")
    public static void rustbucketCrawlsForItsServerToo(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCrawlsForItsServerToo(helper);
    }

    @GameTest(template = "empty", batch = "rv_assets")
    public static void rustbucketAssetsMatchCode(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketAssetsMatchCode(helper);
    }

    @GameTest(template = "empty", batch = "rv_stance")
    public static void rustbucketStanceLeansWithTheGround(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStanceLeansWithTheGround(helper);
    }

    @GameTest(template = "empty", batch = "rv_ease")
    public static void rustbucketStanceEasesAndSnaps(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStanceEasesAndSnaps(helper);
    }

    @GameTest(template = "empty", batch = "rv_lean_seats")
    public static void rustbucketLeaningSeatsMatchTheModel(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketLeaningSeatsMatchTheModel(helper);
    }

    @GameTest(template = "empty", batch = "rv_wheels")
    public static void rustbucketWheelsRollAndSteer(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWheelsRollAndSteer(helper);
    }

    @GameTest(template = "empty", batch = "rv_thrusting")
    public static void rustbucketThrustingFollowsTheEnergy(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketThrustingFollowsTheEnergy(helper);
    }

    @GameTest(template = "empty", batch = "rv_stance_moves_nothing")
    public static void rustbucketStanceMovesNothing(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStanceMovesNothing(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_hits_where_he_looks")
    public static void rustbucketBeamHitsWhereHeLooks(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamHitsWhereHeLooks(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_spares_its_own")
    public static void rustbucketBeamSparesItsOwn(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamSparesItsOwn(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_stops_at_blocks")
    public static void rustbucketBeamStopsAtBlocks(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamStopsAtBlocks(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_has_a_range")
    public static void rustbucketBeamHasARange(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamHasARange(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_is_paced")
    public static void rustbucketBeamIsPaced(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamIsPaced(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_needs_a_working_vehicle")
    public static void rustbucketBeamNeedsAWorkingVehicle(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamNeedsAWorkingVehicle(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_keys_are_the_drivers")
    public static void rustbucketKeysAreTheDrivers(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketKeysAreTheDrivers(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_power_keys_are_sent_from_the_wheel")
    public static void rustbucketPowerKeysAreSentFromTheWheel(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketPowerKeysAreSentFromTheWheel(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_hits_a_limb")
    public static void rustbucketBeamHitsALimb(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamHitsALimb(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_and_other_rustbuckets")
    public static void rustbucketBeamAndOtherRustbuckets(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamAndOtherRustbuckets(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_weapon_flags_clear")
    public static void rustbucketWeaponFlagsClear(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketWeaponFlagsClear(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_needs_thrusters")
    public static void rustbucketRamNeedsThrusters(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamNeedsThrusters(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_grows_with_speed")
    public static void rustbucketRamGrowsWithSpeed(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamGrowsWithSpeed(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_hits_once_a_second")
    public static void rustbucketRamHitsOnceASecond(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamHitsOnceASecond(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_only_going_forwards")
    public static void rustbucketRamOnlyGoingForwards(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamOnlyGoingForwards(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_takes_no_claimed_speed")
    public static void rustbucketRamTakesNoClaimedSpeed(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamTakesNoClaimedSpeed(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_spares_friends")
    public static void rustbucketRamSparesFriends(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamSparesFriends(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_throws_aside")
    public static void rustbucketRamThrowsAside(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamThrowsAside(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_counts_a_boss_once")
    public static void rustbucketRamCountsABossOnce(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamCountsABossOnce(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_kills_count_for_the_driver")
    public static void rustbucketKillsCountForTheDriver(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketKillsCountForTheDriver(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_weapons_are_no_alien_punch")
    public static void rustbucketWeaponsAreNoAlienPunch(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketWeaponsAreNoAlienPunch(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_weapons_break_nothing")
    public static void rustbucketWeaponsBreakNothing(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketWeaponsBreakNothing(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_spares_mounts")
    public static void rustbucketBeamSparesMounts(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamSparesMounts(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_spares_mounts")
    public static void rustbucketRamSparesMounts(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamSparesMounts(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_passes_spared_players")
    public static void rustbucketBeamPassesSparedPlayers(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamPassesSparedPlayers(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_ram_needs_its_run_lit")
    public static void rustbucketRamNeedsItsRunLit(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamNeedsItsRunLit(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_follows_the_lean_nose_up")
    public static void rustbucketBeamFollowsTheLeanNoseUp(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamFollowsTheLeanNoseUp(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_follows_the_lean_nose_down")
    public static void rustbucketBeamFollowsTheLeanNoseDown(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamFollowsTheLeanNoseDown(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_follows_the_lean_on_its_side")
    public static void rustbucketBeamFollowsTheLeanOnItsSide(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamFollowsTheLeanOnItsSide(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_fires_beside_a_wall")
    public static void rustbucketBeamFiresBesideAWall(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamFiresBesideAWall(helper);
    }

    @GameTest(template = "empty", batch = "rv_w_beam_loads_nothing")
    public static void rustbucketBeamLoadsNothing(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamLoadsNothing(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_needs_the_pod")
    public static void rustbucketMissileNeedsThePod(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileNeedsThePod(helper);
    }

    @GameTest(template = "empty", batch = "adv_guide")
    public static void readingTheGuideDoesYourHomework(GameTestHelper helper) {
        AdvancementTestChecks.readingTheGuideDoesYourHomework(helper,
                advancementPlayer(helper, "advGuide"));
    }

    @GameTest(template = "empty", batch = "adv_second")
    public static void onlyASecondPowerThatWentOffIsDoubleTrouble(GameTestHelper helper) {
        AdvancementTestChecks.onlyASecondPowerThatWentOffIsDoubleTrouble(helper,
                advancementPlayer(helper, "advSecond"));
    }

    @GameTest(template = "empty", batch = "adv_waybig")
    public static void onlyWayBigIsSkyHigh(GameTestHelper helper) {
        AdvancementTestChecks.onlyWayBigIsSkyHigh(helper, advancementPlayer(helper, "advWayBig"));
    }

    @GameTest(template = "empty", batch = "adv_hunters")
    public static void defeatingTheHuntersCounts(GameTestHelper helper) {
        AdvancementTestChecks.defeatingTheHuntersCounts(helper,
                advancementPlayer(helper, "advHunters"));
    }

    @GameTest(template = "empty", batch = "adv_frogs")
    public static void backToTheLabNeedsBothMutants(GameTestHelper helper) {
        AdvancementTestChecks.backToTheLabNeedsBothMutants(helper,
                advancementPlayer(helper, "advFrogs"), advancementPlayer(helper, "advBoth"));
    }

    @GameTest(template = "empty", batch = "adv_opener")
    public static void insideJobNeedsTheKey(GameTestHelper helper) {
        AdvancementTestChecks.insideJobNeedsTheKey(helper, advancementPlayer(helper, "advOpener"),
                advancementPlayer(helper, "advLate"));
    }

    @GameTest(template = "empty", batch = "adv_missile")
    public static void rustbucketMissileIsSpecialDelivery(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileIsSpecialDelivery(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_pod_fits")
    public static void rustbucketMissilePodFits(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissilePodFits(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_homes_and_hits")
    public static void rustbucketMissileHomesAndHits(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileHomesAndHits(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_homes_on_what_he_sees")
    public static void rustbucketMissileHomesOnWhatHeSees(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileHomesOnWhatHeSees(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_homes_on_a_limb")
    public static void rustbucketMissileHomesOnALimb(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileHomesOnALimb(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_blast")
    public static void rustbucketMissileBlast(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileBlast(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_spares_its_riders")
    public static void rustbucketMissileSparesItsRiders(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileSparesItsRiders(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_and_other_rustbuckets")
    public static void rustbucketMissileAndOtherRustbuckets(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileAndOtherRustbuckets(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_breaks_nothing")
    public static void rustbucketMissileBreaksNothing(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileBreaksNothing(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_is_paced")
    public static void rustbucketMissileIsPaced(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileIsPaced(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_starts_clear")
    public static void rustbucketMissileStartsClear(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileStartsClear(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_judges_at_the_blast")
    public static void rustbucketMissileJudgesAtTheBlast(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileJudgesAtTheBlast(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_follows_its_firer")
    public static void rustbucketMissileFollowsItsFirer(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileFollowsItsFirer(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_wrecks_over_both_riders")
    public static void rustbucketMissileWrecksOverBothRiders(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileWrecksOverBothRiders(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_sixsix_missile_wrecks_over_both_riders")
    public static void rustbucketSixSixMissileWrecksOverBothRiders(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketSixSixMissileWrecksOverBothRiders(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_passes_over_the_untouchable")
    public static void rustbucketMissilePassesOverTheUntouchable(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissilePassesOverTheUntouchable(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_spares_mounts")
    public static void rustbucketMissileSparesMounts(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileSparesMounts(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_trips_nothing")
    public static void rustbucketMissileTripsNothing(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileTripsNothing(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_finds_its_firer_respawned")
    public static void rustbucketMissileFindsItsFirerRespawned(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileFindsItsFirerRespawned(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_survives_a_save")
    public static void rustbucketMissileSurvivesASave(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileSurvivesASave(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_flies_by_itself")
    public static void rustbucketMissileFliesByItself(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileFliesByItself(helper);
    }

    @GameTest(template = "empty", batch = "rv_m_loads_nothing")
    public static void rustbucketMissileLoadsNothing(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileLoadsNothing(helper);
    }

    @GameTest(template = "empty", batch = "rv_inventory_key")
    public static void rustbucketInventoryKeyPicksTheInventory(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketInventoryKeyPicksTheInventory(helper);
    }

    @GameTest(template = "empty", batch = "rv_feel_hud_reads")
    public static void rustbucketHudReadsTheVehicle(GameTestHelper helper) {
        RustbucketFeelTestChecks.rustbucketHudReadsTheVehicle(helper);
    }

    @GameTest(template = "empty", batch = "rv_feel_hud_clear")
    public static void rustbucketHudKeepsClear(GameTestHelper helper) {
        RustbucketFeelTestChecks.rustbucketHudKeepsClear(helper);
    }

    @GameTest(template = "empty", batch = "rv_feel_loops")
    public static void rustbucketLoopsPlayOnlyWhenDriven(GameTestHelper helper) {
        RustbucketFeelTestChecks.rustbucketLoopsPlayOnlyWhenDriven(helper);
    }

    @GameTest(template = "empty", batch = "rv_feel_camera")
    public static void rustbucketCameraSitsBack(GameTestHelper helper) {
        RustbucketFeelTestChecks.rustbucketCameraSitsBack(helper);
    }

    @GameTest(template = "empty", batch = "rv_content_recipes")
    public static void rustbucketRecipesResolve(GameTestHelper helper) {
        RustbucketContentTestChecks.rustbucketRecipesResolve(helper);
    }

    @GameTest(template = "empty", batch = "rv_content_advancement")
    public static void rustbucketAdvancementLoads(GameTestHelper helper) {
        RustbucketContentTestChecks.rustbucketAdvancementLoads(helper);
    }
}
