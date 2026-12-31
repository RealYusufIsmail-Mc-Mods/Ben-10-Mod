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
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Fabric registration of {@link GameTestChecks} (entrypoint {@code fabric-gametest}). */
public class FabricGameTests implements FabricGameTest {

    @GameTest(template = EMPTY_STRUCTURE)
    public void crabHasAttributes(GameTestHelper helper) {
        GameTestChecks.crabHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vilgaxHasAttributes(GameTestHelper helper) {
        GameTestChecks.vilgaxHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void foreverKnightHasAttributes(GameTestHelper helper) {
        GameTestChecks.foreverKnightHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void foreverKnightSlashesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.foreverKnightSlashesOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void foreverKnightBlockCutsFrontalDamage(GameTestHelper helper) {
        GameTestChecks.foreverKnightBlockCutsFrontalDamage(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void foreverKnightLootDropsIron(GameTestHelper helper) {
        GameTestChecks.foreverKnightLootDropsIron(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void foreverKnightSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.foreverKnightSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void riftKeyRecipeResolves(GameTestHelper helper) {
        GameTestChecks.riftKeyRecipeResolves(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void zsSkayrLootDropsMasterControlAndShard(GameTestHelper helper) {
        GameTestChecks.zsSkayrLootDropsMasterControlAndShard(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void riftSavedDataSurvivesSaveAndLoad(GameTestHelper helper) {
        GameTestChecks.riftSavedDataSurvivesSaveAndLoad(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_upkeep", timeoutTicks = 2000)
    public void riftUpkeepsGateAndArrival(GameTestHelper helper) {
        GameTestChecks.riftUpkeepsGateAndArrival(helper, player(helper, "riftUpkeep"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_landing")
    public void riftReturnsToWhereThePlayerWas(GameTestHelper helper) {
        GameTestChecks.riftReturnsToWhereThePlayerWas(helper, player(helper, "riftLanding"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void dimensionChangeResendsAbilitiesAndEffects(GameTestHelper helper) {
        GameTestChecks.dimensionChangeResendsAbilitiesAndEffects(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_return", timeoutTicks = 2000)
    public void riftReturnPointKeptUntilLeaving(GameTestHelper helper) {
        GameTestChecks.riftReturnPointKeptUntilLeaving(helper, player(helper, "riftReturn"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_fallback")
    public void riftLeaveFallsBackSafely(GameTestHelper helper) {
        GameTestChecks.riftLeaveFallsBackSafely(helper, player(helper, "riftFallback"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_stale")
    public void riftFightIdsGoStale(GameTestHelper helper) {
        GameTestChecks.riftFightIdsGoStale(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_loot", timeoutTicks = 2000)
    public void riftUnpaidLootPaidOnce(GameTestHelper helper) {
        GameTestChecks.riftUnpaidLootPaidOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_key")
    public void riftKeyComesBackAfterRiftDeath(GameTestHelper helper) {
        GameTestChecks.riftKeyComesBackAfterRiftDeath(helper, player(helper, "riftKeyBack"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void riftKeyOpensOnePortal(GameTestHelper helper) {
        GameTestChecks.riftKeyOpensOnePortal(helper, player(helper, "riftKeyOpens"));
    }

    // a real player in the world makes far-off clones and guards of other tests despawn
    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_portal", timeoutTicks = 200)
    public void riftPortalTakesPlayersNotMobs(GameTestHelper helper) {
        GameTestChecks.riftPortalTakesPlayersNotMobs(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 240)
    public void riftPortalCloses(GameTestHelper helper) {
        GameTestChecks.riftPortalCloses(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_gate")
    public void riftOldExitGateRemovesItself(GameTestHelper helper) {
        GameTestChecks.riftOldExitGateRemovesItself(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_arena")
    public void riftArenaBuildsAndRestores(GameTestHelper helper) {
        GameTestChecks.riftArenaBuildsAndRestores(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void diagonRiftDataLoaded(GameTestHelper helper) {
        GameTestChecks.diagonRiftDataLoaded(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creativeTabListsEveryItemOnce(GameTestHelper helper) {
        GameTestChecks.creativeTabListsEveryItemOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void tallFormsRefusedInLowTunnel(GameTestHelper helper) {
        GameTestChecks.tallFormsRefusedInLowTunnel(helper,
                player(helper, "tallFormsRefusedInLowTunnel"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wayBigReachesGroundWithItems(GameTestHelper helper) {
        GameTestChecks.wayBigReachesGroundWithItems(helper,
                player(helper, "wayBigReachesGroundWithItems"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sixsixHasAttributes(GameTestHelper helper) {
        GameTestChecks.sixsixHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sixsixBladesHurtOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.sixsixBladesHurtOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sixsixMissilesFlyOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.sixsixMissilesFlyOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 240)
    public void sixsixCirclesThenAttacks(GameTestHelper helper) {
        GameTestChecks.sixsixCirclesThenAttacks(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sixsixOutrunsASprintingPlayer(GameTestHelper helper) {
        GameTestChecks.sixsixOutrunsASprintingPlayer(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sixsixLootAlwaysDropsBlade(GameTestHelper helper) {
        GameTestChecks.sixsixLootAlwaysDropsBlade(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sixsixHuntsOnlyOmnitrixWearers(GameTestHelper helper) {
        GameTestChecks.sixsixHuntsOnlyOmnitrixWearers(helper,
                player(helper, "sixsixHuntsOnlyOmnitrixWearers"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void sixsixFliesInAboveHisMark(GameTestHelper helper) {
        GameTestChecks.sixsixFliesInAboveHisMark(helper,
                player(helper, "sixsixFliesInAboveHisMark"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void techadonHasAttributes(GameTestHelper helper) {
        GameTestChecks.techadonHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void techadonCannonFiresOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.techadonCannonFiresOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void techadonStompHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.techadonStompHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void techadonLootAlwaysDropsCore(GameTestHelper helper) {
        GameTestChecks.techadonLootAlwaysDropsCore(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void techadonSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.techadonSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantFrogHasAttributes(GameTestHelper helper) {
        GameTestChecks.mutantFrogHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantFrogLeapHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.mutantFrogLeapHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantFrogTongueHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.mutantFrogTongueHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantFrogLootDrops(GameTestHelper helper) {
        GameTestChecks.mutantFrogLootDrops(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantFrogSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.mutantFrogSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantBatHasAttributes(GameTestHelper helper) {
        GameTestChecks.mutantBatHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantBatSwoopHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.mutantBatSwoopHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantBatScreechSlowsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.mutantBatScreechSlowsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantBatLootDrops(GameTestHelper helper) {
        GameTestChecks.mutantBatLootDrops(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void mutantBatSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.mutantBatSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void flyingMobsCanFly(GameTestHelper helper) {
        GameTestChecks.flyingMobsCanFly(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixCowHasAttributes(GameTestHelper helper) {
        GameTestChecks.omnitrixCowHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixCowLootDropsApples(GameTestHelper helper) {
        GameTestChecks.omnitrixCowLootDropsApples(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixCowSpawnRulesAreRegistered(GameTestHelper helper) {
        GameTestChecks.omnitrixCowSpawnRulesAreRegistered(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void livingNullVoidMobsHaveAttributes(GameTestHelper helper) {
        GameTestChecks.livingNullVoidMobsHaveAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nullVoidLootTablesContainDrops(GameTestHelper helper) {
        GameTestChecks.nullVoidLootTablesContainDrops(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void prisonVaultUsesKeyAndOpens(GameTestHelper helper) {
        GameTestChecks.prisonVaultUsesKeyAndOpens(helper,
                player(helper, "prisonVaultUsesKeyAndOpens"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nullVoidGliderSlowsFalling(GameTestHelper helper) {
        GameTestChecks.nullVoidGliderSlowsFalling(helper,
                player(helper, "nullVoidGliderSlowsFalling"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void toolsHaveVanillaStats(GameTestHelper helper) {
        GameTestChecks.toolsHaveVanillaStats(helper, player(helper, "toolsHaveVanillaStats"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void plumberBlasterRecipeLoads(GameTestHelper helper) {
        GameTestChecks.plumberBlasterRecipeLoads(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
    public void prisonWardenRespectsPrisonerCap(GameTestHelper helper) {
        GameTestChecks.prisonWardenRespectsPrisonerCap(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vilgaxSwitchesPhaseAtHalfHealth(GameTestHelper helper) {
        GameTestChecks.vilgaxSwitchesPhaseAtHalfHealth(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void deadVilgaxDropsItsSwing(GameTestHelper helper) {
        GameTestChecks.deadVilgaxDropsItsSwing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void deadKraabDropsItsClaw(GameTestHelper helper) {
        GameTestChecks.deadKraabDropsItsClaw(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vilgaxBodyLastsForItsCollapse(GameTestHelper helper) {
        GameTestChecks.vilgaxBodyLastsForItsCollapse(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vilgaxMeleeDamagesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.vilgaxMeleeDamagesOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void kraabAttacksOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.kraabAttacksOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void kraabBoltLeavesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.kraabBoltLeavesOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void droneStrikesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.droneStrikesOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void prisonerSwingsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.prisonerSwingsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wardenBatonLandsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.wardenBatonLandsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wardenGuardsAppearOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.wardenGuardsAppearOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lepidopterranSpitLeavesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.lepidopterranSpitLeavesOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void guardianBeamPullsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.guardianBeamPullsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void zsSkayrBoltLeavesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.zsSkayrBoltLeavesOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vilgaxMeleeCancelsWhenTargetLeavesReach(GameTestHelper helper) {
        GameTestChecks.vilgaxMeleeCancelsWhenTargetLeavesReach(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vilgaxSlamLandsAfterWindUp(GameTestHelper helper) {
        GameTestChecks.vilgaxSlamLandsAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void kraabLootDropsClaw(GameTestHelper helper) {
        GameTestChecks.kraabLootDropsClaw(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vilgaxLootDropsCore(GameTestHelper helper) {
        GameTestChecks.vilgaxLootDropsCore(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vilgaxBeaconRecipeLoads(GameTestHelper helper) {
        GameTestChecks.vilgaxBeaconRecipeLoads(helper);
    }

    // The dimension itself and the projector round trip are checked on Forge only: this test server
    // never
    // loads datapack dimensions (see GameTestChecks.nullVoidWorldgenDataLoaded).
    @GameTest(template = EMPTY_STRUCTURE)
    public void nullVoidWorldgenDataLoaded(GameTestHelper helper) {
        GameTestChecks.nullVoidWorldgenDataLoaded(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void zsSkayrAttributesAndLoot(GameTestHelper helper) {
        GameTestChecks.zsSkayrAttributesAndLoot(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void masterControlUnlocksAliensAndDisablesTimeout(GameTestHelper helper) {
        GameTestChecks.masterControlUnlocksAliensAndDisablesTimeout(helper,
                player(helper, "masterControlUnlocksAliensAndDisablesTimeout"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void masterControlRequiresWatch(GameTestHelper helper) {
        GameTestChecks.masterControlRequiresWatch(helper,
                player(helper, "masterControlRequiresWatch"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nullCrystalOreDropsCrystal(GameTestHelper helper) {
        GameTestChecks.nullCrystalOreDropsCrystal(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nullVoidProjectorRecipeLoads(GameTestHelper helper) {
        GameTestChecks.nullVoidProjectorRecipeLoads(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cutInAsksForTheAlienOnce(GameTestHelper helper) {
        GameTestChecks.cutInAsksForTheAlienOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void powerKeyRepeatsAfterRespawn(GameTestHelper helper) {
        GameTestChecks.powerKeyRepeatsAfterRespawn(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void xlr8RunsOnWater(GameTestHelper helper) {
        GameTestChecks.xlr8RunsOnWater(helper, player(helper, "xlr8RunsOnWater"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void starterGliderFallsBackToChest(GameTestHelper helper) {
        GameTestChecks.starterGliderFallsBackToChest(helper,
                player(helper, "starterGliderFallsBackToChest"));
    }

    // The projector landing test needs the Null Void dimension, which Fabric's GameTest server
    // never loads, so Fabric runs the parts that do not: spawn rules and the footing check.
    @GameTest(template = EMPTY_STRUCTURE)
    public void nullVoidMobsNeedGround(GameTestHelper helper) {
        GameTestChecks.nullVoidMobsNeedGround(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nullVoidLandingKeepsFromEdges(GameTestHelper helper) {
        GameTestChecks.nullVoidLandingKeepsFromEdges(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void prisonChestLoot(GameTestHelper helper) {
        GameTestChecks.prisonChestLoot(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nullVoidFortressChestLoot(GameTestHelper helper) {
        GameTestChecks.nullVoidFortressChestLoot(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void hunterSpawnSchedulePersistsAndIsOneShot(GameTestHelper helper) {
        GameTestChecks.hunterSpawnSchedulePersistsAndIsOneShot(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void equippedPlayerMigrationSchedulesKraab(GameTestHelper helper) {
        GameTestChecks.equippedPlayerMigrationSchedulesKraab(helper,
                player(helper, "equippedPlayerMigrationSchedulesKraab"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void oreFeaturesLoaded(GameTestHelper helper) {
        GameTestChecks.oreFeaturesLoaded(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixCrashSiteFeatureRegistered(GameTestHelper helper) {
        GameTestChecks.omnitrixCrashSiteFeatureRegistered(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixPodDropsWatch(GameTestHelper helper) {
        GameTestChecks.omnitrixPodDropsWatch(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixCrafterWatchRecipeLoaded(GameTestHelper helper) {
        GameTestChecks.omnitrixCrafterWatchRecipeLoaded(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixScanUnlocksWildmutt(GameTestHelper helper) {
        GameTestChecks.omnitrixScanUnlocksWildmutt(helper,
                player(helper, "omnitrixScanUnlocksWildmutt"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixRepeatScanIsSafe(GameTestHelper helper) {
        GameTestChecks.omnitrixRepeatScanIsSafe(helper, player(helper, "omnitrixRepeatScanIsSafe"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixScanRequiresEquippedAndUntransformedPlayer(GameTestHelper helper) {
        GameTestChecks.omnitrixScanRequiresEquippedAndUntransformedPlayer(helper,
                player(helper, "omnitrixScanRequiresEquippedAndUntransformedPlayer"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixScanBuddingAmethystUnlocksDiamondhead(GameTestHelper helper) {
        GameTestChecks.omnitrixScanBuddingAmethystUnlocksDiamondhead(helper,
                player(helper, "omnitrixScanBuddingAmethystUnlocksDiamondhead"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void recipesReachPlayers(GameTestHelper helper) {
        GameTestChecks.recipesReachPlayers(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void recipesLoaded(GameTestHelper helper) {
        GameTestChecks.recipesLoaded(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixCrafterPlaces(GameTestHelper helper) {
        GameTestChecks.omnitrixCrafterPlaces(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void aliensLoaded(GameTestHelper helper) {
        GameTestChecks.aliensLoaded(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void alienTransformAnimationIsPerPlayer(GameTestHelper helper) {
        GameTestChecks.alienTransformAnimationIsPerPlayer(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixTransformIsServerValidated(GameTestHelper helper) {
        GameTestChecks.omnitrixTransformIsServerValidated(helper,
                player(helper, "omnitrixTransformIsServerValidated"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixWatchEquipsAndConsumes(GameTestHelper helper) {
        GameTestChecks.omnitrixWatchEquipsAndConsumes(helper,
                player(helper, "omnitrixWatchEquipsAndConsumes"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixSecondUseDoesNotConsume(GameTestHelper helper) {
        GameTestChecks.omnitrixSecondUseDoesNotConsume(helper,
                player(helper, "omnitrixSecondUseDoesNotConsume"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixEquippedStateRoundTrips(GameTestHelper helper) {
        GameTestChecks.omnitrixEquippedStateRoundTrips(helper,
                player(helper, "omnitrixEquippedStateRoundTrips"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void omnitrixTimeoutReverts(GameTestHelper helper) {
        GameTestChecks.omnitrixTimeoutReverts(helper, player(helper, "omnitrixTimeoutReverts"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void shotsClearALowWall(GameTestHelper helper) {
        GameTestChecks.shotsClearALowWall(helper, player(helper, "shotsClearALowWall"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void huntersLeaveCreativePlayersAlone(GameTestHelper helper) {
        GameTestChecks.huntersLeaveCreativePlayersAlone(helper,
                player(helper, "huntersLeaveCreative"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void dialGroupsAliensInTens(GameTestHelper helper) {
        GameTestChecks.dialGroupsAliensInTens(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void diamondheadFiresCrystalShards(GameTestHelper helper) {
        GameTestChecks.diamondheadFiresCrystalShards(helper,
                player(helper, "diamondheadFiresCrystalShards"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void heatblastPowerSpawnsFireball(GameTestHelper helper) {
        GameTestChecks.heatblastPowerSpawnsFireball(helper,
                player(helper, "heatblastPowerSpawnsFireball"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void alienPowerCooldownBlocksImmediateUse(GameTestHelper helper) {
        GameTestChecks.alienPowerCooldownBlocksImmediateUse(helper,
                player(helper, "alienPowerCooldownBlocksImmediateUse"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void alienEyeHeightTracksTransformation(GameTestHelper helper) {
        GameTestChecks.alienEyeHeightTracksTransformation(helper,
                player(helper, "alienEyeHeightTracksTransformation"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void heatblastFireballDamagesVilgax(GameTestHelper helper) {
        GameTestChecks.heatblastFireballDamagesVilgax(helper,
                player(helper, "heatblastFireballDamagesVilgax"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fourArmsSlamDamagesVilgax(GameTestHelper helper) {
        GameTestChecks.fourArmsSlamDamagesVilgax(helper,
                player(helper, "fourArmsSlamDamagesVilgax"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fourArmsComboCyclesAndHaymaker(GameTestHelper helper) {
        GameTestChecks.fourArmsComboCyclesAndHaymaker(helper,
                player(helper, "fourArmsComboCyclesAndHaymaker"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fourArmsLoaderHookAdvancesCombo(GameTestHelper helper) {
        GameTestChecks.fourArmsLoaderHookAdvancesCombo(helper,
                player(helper, "fourArmsLoaderHookAdvancesCombo"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fourArmsGuardCutsFrontalDamage(GameTestHelper helper) {
        GameTestChecks.fourArmsGuardCutsFrontalDamage(helper,
                player(helper, "fourArmsGuardCutsFrontalDamage"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fourArmsThunderClap(GameTestHelper helper) {
        GameTestChecks.fourArmsThunderClap(helper, player(helper, "fourArmsThunderClap"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void alienHudSnapshotCarriesFourArms(GameTestHelper helper) {
        GameTestChecks.alienHudSnapshotCarriesFourArms(helper,
                player(helper, "alienHudSnapshotCarriesFourArms"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fourArmsGuardRealHurt(GameTestHelper helper) {
        GameTestChecks.fourArmsGuardRealHurt(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void originalSeriesDnaSourcesUnlock(GameTestHelper helper) {
        GameTestChecks.originalSeriesDnaSourcesUnlock(helper,
                player(helper, "originalSeriesDnaSourcesUnlock"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cannonRollMovesPlayerAndHitsMobs(GameTestHelper helper) {
        GameTestChecks.cannonRollMovesPlayerAndHitsMobs(helper,
                player(helper, "cannonRollMovesPlayerAndHitsMobs"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cannonRollStopsAtWall(GameTestHelper helper) {
        GameTestChecks.cannonRollStopsAtWall(helper, player(helper, "cannonRollStopsAtWall"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vineGrabPullsMobCloser(GameTestHelper helper) {
        GameTestChecks.vineGrabPullsMobCloser(helper, player(helper, "vineGrabPullsMobCloser"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vineGrabPullsPlayerToBlock(GameTestHelper helper) {
        GameTestChecks.vineGrabPullsPlayerToBlock(helper,
                player(helper, "vineGrabPullsPlayerToBlock"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vineGrabWithNothingInRangeKeepsCooldown(GameTestHelper helper) {
        GameTestChecks.vineGrabWithNothingInRangeKeepsCooldown(helper,
                player(helper, "vineGrabWithNothingInRangeKeepsCooldown"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void dittoSplitSpawnsClonesThatExpire(GameTestHelper helper) {
        GameTestChecks.dittoSplitSpawnsClonesThatExpire(helper,
                player(helper, "dittoSplitSpawnsClonesThatExpire"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void eyeBeamDamagesAndIgnitesTarget(GameTestHelper helper) {
        GameTestChecks.eyeBeamDamagesAndIgnitesTarget(helper,
                player(helper, "eyeBeamDamagesAndIgnitesTarget"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void eyeBeamIsBlockedByWalls(GameTestHelper helper) {
        GameTestChecks.eyeBeamIsBlockedByWalls(helper, player(helper, "eyeBeamIsBlockedByWalls"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vineGrabRefusesBossesAndOwnClones(GameTestHelper helper) {
        GameTestChecks.vineGrabRefusesBossesAndOwnClones(helper,
                player(helper, "vineGrabRefusesBossesAndOwnClones"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void vineGrabIgnoresGrassInTheWay(GameTestHelper helper) {
        GameTestChecks.vineGrabIgnoresGrassInTheWay(helper,
                player(helper, "vineGrabIgnoresGrassInTheWay"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cannonRollEndsOnRevert(GameTestHelper helper) {
        GameTestChecks.cannonRollEndsOnRevert(helper, player(helper, "cannonRollEndsOnRevert"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cannonRollEndsWhenPowerIsGone(GameTestHelper helper) {
        GameTestChecks.cannonRollEndsWhenPowerIsGone(helper,
                player(helper, "cannonRollEndsWhenPowerIsGone"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cannonRollClimbsSlabs(GameTestHelper helper) {
        GameTestChecks.cannonRollClimbsSlabs(helper, player(helper, "cannonRollClimbsSlabs"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void eyeBeamSkipsOwnersClone(GameTestHelper helper) {
        GameTestChecks.eyeBeamSkipsOwnersClone(helper, player(helper, "eyeBeamSkipsOwnersClone"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void armorLayerTexturesExist(GameTestHelper helper) {
        GameTestChecks.armorLayerTexturesExist(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void plumberBoltDealsFixedDamage(GameTestHelper helper) {
        GameTestChecks.plumberBoltDealsFixedDamage(helper,
                player(helper, "plumberBoltDealsFixedDamage"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nullVoidProjectorOpensPortal(GameTestHelper helper) {
        GameTestChecks.nullVoidProjectorOpensPortal(helper,
                player(helper, "nullVoidProjectorOpensPortal"));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 80)
    public void nullVoidPortalPullsZombie(GameTestHelper helper) {
        GameTestChecks.nullVoidPortalPullsZombie(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 80)
    public void nullVoidPortalResistsBosses(GameTestHelper helper) {
        GameTestChecks.nullVoidPortalResistsBosses(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 240)
    public void nullVoidPortalCloses(GameTestHelper helper) {
        GameTestChecks.nullVoidPortalCloses(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bossChatterRespectsCooldown(GameTestHelper helper) {
        GameTestChecks.bossChatterRespectsCooldown(helper,
                player(helper, "bossChatterRespectsCooldown"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void creativeCanTransformWithoutUnlocking(GameTestHelper helper) {
        GameTestChecks.creativeCanTransformWithoutUnlocking(helper,
                player(helper, "creativeCanTransformWithoutUnlocking"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void timeoutStartsRechargeAndBlocksTransform(GameTestHelper helper) {
        GameTestChecks.timeoutStartsRechargeAndBlocksTransform(helper,
                player(helper, "timeoutStartsRechargeAndBlocksTransform"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void manualRevertSkipsRecharge(GameTestHelper helper) {
        GameTestChecks.manualRevertSkipsRecharge(helper,
                player(helper, "manualRevertSkipsRecharge"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void deathRevertsToHuman(GameTestHelper helper) {
        GameTestChecks.deathRevertsToHuman(helper, player(helper, "deathRevertsToHuman"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void failSafeCancelsLethalHit(GameTestHelper helper) {
        GameTestChecks.failSafeCancelsLethalHit(helper, player(helper, "failSafeCancelsLethalHit"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void failSafeLoaderHook(GameTestHelper helper) {
        GameTestChecks.failSafeLoaderHook(helper, player(helper, "failSafeLoaderHook"), (player,
                source) -> net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH
                    .invoker()
                    .allowDeath(player, source, 100.0F));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void masterControlHasNoRecharge(GameTestHelper helper) {
        GameTestChecks.masterControlHasNoRecharge(helper,
                player(helper, "masterControlHasNoRecharge"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void guideIsGivenOnceOnJoin(GameTestHelper helper) {
        GameTestChecks.guideIsGivenOnceOnJoin(helper, player(helper, "guideIsGivenOnceOnJoin"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void heatblastSetGrantsAndRevokesFlight(GameTestHelper helper) {
        GameTestChecks.heatblastSetGrantsAndRevokesFlight(helper,
                player(helper, "heatblastSetGrantsAndRevokesFlight"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fourArmsSetWorks(GameTestHelper helper) {
        GameTestChecks.fourArmsSetWorks(helper, player(helper, "fourArmsSetWorks"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void legendaryNeedsFullSet(GameTestHelper helper) {
        GameTestChecks.legendaryNeedsFullSet(helper, player(helper, "legendaryNeedsFullSet"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void advancementTreesLoad(GameTestHelper helper) {
        GameTestChecks.advancementTreesLoad(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void glowMasksMatchTheirTextures(GameTestHelper helper) {
        GameTestChecks.glowMasksMatchTheirTextures(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void aTextureWithoutAGlowMaskHasNoGlow(GameTestHelper helper) {
        GameTestChecks.aTextureWithoutAGlowMaskHasNoGlow(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void guideEntriesHaveTheirText(GameTestHelper helper) {
        FieldGuideTestChecks.guideEntriesHaveTheirText(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void guideAliensComeFromTheData(GameTestHelper helper) {
        FieldGuideTestChecks.guideAliensComeFromTheData(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void guideTextFitsThePages(GameTestHelper helper) {
        FieldGuideTestChecks.guideTextFitsThePages(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void guideGoalsAreTheAdvancements(GameTestHelper helper) {
        FieldGuideTestChecks.guideGoalsAreTheAdvancements(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void advancementsHaveText(GameTestHelper helper) {
        GameTestChecks.advancementsHaveText(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void storyAdvancementsFromOmnitrixHooks(GameTestHelper helper) {
        GameTestChecks.storyAdvancementsFromOmnitrixHooks(helper,
                advancementPlayer(helper, "storyAdvancementsFromOmnitrixHooks"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void storyAdvancementsFromWorldHooks(GameTestHelper helper) {
        GameTestChecks.storyAdvancementsFromWorldHooks(helper,
                advancementPlayer(helper, "storyAdvancementsFromWorldHooks"), false);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void batch2DnaSourcesUnlock(GameTestHelper helper) {
        GameTestChecks.batch2DnaSourcesUnlock(helper, player(helper, "batch2DnaSources"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cosmicRayChargesThenHits(GameTestHelper helper) {
        GameTestChecks.cosmicRayChargesThenHits(helper, player(helper, "cosmicRayCharges"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cosmicRayCancelledByRevert(GameTestHelper helper) {
        GameTestChecks.cosmicRayCancelledByRevert(helper, player(helper, "cosmicRayCancell"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void howlHitsOnlyInFront(GameTestHelper helper) {
        GameTestChecks.howlHitsOnlyInFront(helper, player(helper, "howlHitsOnlyInFr"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bandageGrabPullsAndBinds(GameTestHelper helper) {
        GameTestChecks.bandageGrabPullsAndBinds(helper, player(helper, "bandageGrabPulls"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lightningStrikeChains(GameTestHelper helper) {
        GameTestChecks.lightningStrikeChains(helper, player(helper, "lightningStrikeC"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wayBigRefusedWithoutRoom(GameTestHelper helper) {
        GameTestChecks.wayBigRefusedWithoutRoom(helper, player(helper, "wayBigRefusedWit"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wayBigShiftsAwayFromWall(GameTestHelper helper) {
        GameTestChecks.wayBigShiftsAwayFromWall(helper, player(helper, "wayBigShiftsAway"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wayBigRevertsWhenRoomIsLost(GameTestHelper helper) {
        GameTestChecks.wayBigRevertsWhenRoomIsLost(helper, player(helper, "wayBigRevertsWhe"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wayBigSizeAndStepRestored(GameTestHelper helper) {
        GameTestChecks.wayBigSizeAndStepRestored(helper, player(helper, "wayBigSizeAndSte"));
    }

    /**
     * Like Forge, Fabric's fake players don't earn advancements, so the advancement tests use a
     * plain ServerPlayer with a connection that drops every packet.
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

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_fight", timeoutTicks = 2000)
    public void riftFightSpawnsBossAndShrines(GameTestHelper helper) {
        GameTestChecks.riftFightSpawnsBossAndShrines(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_watchdog", timeoutTicks = 2000)
    public void riftWatchdogReplacesAMissingBoss(GameTestHelper helper) {
        GameTestChecks.riftWatchdogReplacesAMissingBoss(helper, player(helper, "riftWatch"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_win", timeoutTicks = 2000)
    public void riftWinPaysOnePerPlayer(GameTestHelper helper) {
        GameTestChecks.riftWinPaysOnePerPlayer(helper, advancementPlayer(helper, "riftFirst"),
                advancementPlayer(helper, "riftDead"), advancementPlayer(helper, "riftWatcher"),
                player(helper, "riftLate"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "cleared_space", timeoutTicks = 200)
    public void clearedSpaceStaysEmpty(GameTestHelper helper) {
        GameTestChecks.clearedSpaceStaysEmpty(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_range", timeoutTicks = 200)
    public void diagonIgnoresDistantAttackers(GameTestHelper helper) {
        GameTestChecks.diagonIgnoresDistantAttackers(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_high", timeoutTicks = 200)
    public void diagonLightningReachesHighTargets(GameTestHelper helper) {
        GameTestChecks.diagonLightningReachesHighTargets(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_stored", timeoutTicks = 200)
    public void riftOwedLootIsStoredFirst(GameTestHelper helper) {
        GameTestChecks.riftOwedLootIsStoredFirst(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_peaceful", timeoutTicks = 2000)
    public void riftDiagonWaitsOutPeaceful(GameTestHelper helper) {
        GameTestChecks.riftDiagonWaitsOutPeaceful(helper, player(helper, "riftPeaceful"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rift_owed", timeoutTicks = 2000)
    public void riftLootSurvivesStopsAndAbandonment(GameTestHelper helper) {
        GameTestChecks.riftLootSurvivesStopsAndAbandonment(helper, player(helper, "riftOwed"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void diagonMobsHaveAttributes(GameTestHelper helper) {
        GameTestChecks.diagonMobsHaveAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void diagonMobLootDrops(GameTestHelper helper) {
        GameTestChecks.diagonMobLootDrops(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void esotericaBoltHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.esotericaBoltHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void esotericaDaggerHurtsOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.esotericaDaggerHurtsOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lucubraLeapBitesOnlyAfterWindUp(GameTestHelper helper) {
        GameTestChecks.lucubraLeapBitesOnlyAfterWindUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void lucubraLatchHurtsAndTimesOut(GameTestHelper helper) {
        GameTestChecks.lucubraLatchHurtsAndTimesOut(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void lucubraLatchBreaksWhenHit(GameTestHelper helper) {
        GameTestChecks.lucubraLatchBreaksWhenHit(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void lucubraSwarmGivesAPause(GameTestHelper helper) {
        GameTestChecks.lucubraSwarmGivesAPause(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void lucubraLatchBlockedByHelmetAndCreative(GameTestHelper helper) {
        GameTestChecks.lucubraLatchBlockedByHelmetAndCreative(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void lucubraLatchNeverSticks(GameTestHelper helper) {
        GameTestChecks.lucubraLatchNeverSticks(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void esotericaDodgesBehindAttacker(GameTestHelper helper) {
        GameTestChecks.esotericaDodgesBehindAttacker(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void esotericaDodgesProjectiles(GameTestHelper helper) {
        GameTestChecks.esotericaDodgesProjectiles(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void esotericaDoesNotDodgeWithoutRoom(GameTestHelper helper) {
        GameTestChecks.esotericaDoesNotDodgeWithoutRoom(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void staleRiftMobsRemoveThemselves(GameTestHelper helper) {
        GameTestChecks.staleRiftMobsRemoveThemselves(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void riftMobsSpareEachOther(GameTestHelper helper) {
        GameTestChecks.riftMobsSpareEachOther(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_slam", timeoutTicks = 200)
    public void diagonSlamHitsInFrontOnly(GameTestHelper helper) {
        GameTestChecks.diagonSlamHitsInFrontOnly(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_ring", timeoutTicks = 200)
    public void diagonRingMissesAJumpAndAWall(GameTestHelper helper) {
        GameTestChecks.diagonRingMissesAJumpAndAWall(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_lightning", timeoutTicks = 200)
    public void diagonLightningStaysOnItsMark(GameTestHelper helper) {
        GameTestChecks.diagonLightningStaysOnItsMark(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_wounded", timeoutTicks = 200)
    public void diagonWoundedLightningIsWeaker(GameTestHelper helper) {
        GameTestChecks.diagonWoundedLightningIsWeaker(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_reflect", timeoutTicks = 200)
    public void diagonAscalonSendsLightningBack(GameTestHelper helper) {
        GameTestChecks.diagonAscalonSendsLightningBack(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_shrines", timeoutTicks = 300)
    public void diagonShrinesHealHim(GameTestHelper helper) {
        GameTestChecks.diagonShrinesHealHim(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_sever", timeoutTicks = 400)
    public void diagonSeveredTentacleStaggersAndReturns(GameTestHelper helper) {
        GameTestChecks.diagonSeveredTentacleStaggersAndReturns(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_submerge", timeoutTicks = 400)
    public void diagonTentaclesSubmergeAtTheChangeAndDeath(GameTestHelper helper) {
        GameTestChecks.diagonTentaclesSubmergeAtTheChangeAndDeath(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_rain", timeoutTicks = 300)
    public void diagonAcidRainStopsAtARoof(GameTestHelper helper) {
        GameTestChecks.diagonAcidRainStopsAtARoof(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_blink", timeoutTicks = 200)
    public void diagonBlinkShowsWhereItLands(GameTestHelper helper) {
        GameTestChecks.diagonBlinkShowsWhereItLands(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_waves", timeoutTicks = 300)
    public void diagonWavesRespectTheCaps(GameTestHelper helper) {
        GameTestChecks.diagonWavesRespectTheCaps(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_spare", timeoutTicks = 400)
    public void diagonAttacksSpareRiftMobsAndCreative(GameTestHelper helper) {
        GameTestChecks.diagonAttacksSpareRiftMobsAndCreative(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_reload_tentacles", timeoutTicks = 400)
    public void diagonTakesHisTentaclesBackAfterAReload(GameTestHelper helper) {
        GameTestChecks.diagonTakesHisTentaclesBackAfterAReload(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_nobody", timeoutTicks = 400)
    public void diagonGivesUpWithNobodyNear(GameTestHelper helper) {
        GameTestChecks.diagonGivesUpWithNobodyNear(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_attributes", timeoutTicks = 200)
    public void diagonHasAttributes(GameTestHelper helper) {
        GameTestChecks.diagonHasAttributes(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_change", timeoutTicks = 200)
    public void diagonChangesOnceAtHalfHealth(GameTestHelper helper) {
        GameTestChecks.diagonChangesOnceAtHalfHealth(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_parts", timeoutTicks = 200)
    public void diagonHasPartsOnlyAsTheColossus(GameTestHelper helper) {
        GameTestChecks.diagonHasPartsOnlyAsTheColossus(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_head", timeoutTicks = 200)
    public void diagonHeadTakesMore(GameTestHelper helper) {
        GameTestChecks.diagonHeadTakesMore(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_cap", timeoutTicks = 200)
    public void diagonCapsOneHit(GameTestHelper helper) {
        GameTestChecks.diagonCapsOneHit(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_ascalon", timeoutTicks = 200)
    public void diagonFeelsAscalon(GameTestHelper helper) {
        GameTestChecks.diagonFeelsAscalon(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_rift", timeoutTicks = 200)
    public void riftMobsCannotHurtDiagon(GameTestHelper helper) {
        GameTestChecks.riftMobsCannotHurtDiagon(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_changing", timeoutTicks = 200)
    public void diagonCannotBeHurtWhileChanging(GameTestHelper helper) {
        GameTestChecks.diagonCannotBeHurtWhileChanging(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_reload_change", timeoutTicks = 200)
    public void diagonFinishesTheChangeAfterAReload(GameTestHelper helper) {
        GameTestChecks.diagonFinishesTheChangeAfterAReload(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_reload_death", timeoutTicks = 300)
    public void diagonFinishesDyingAfterAReload(GameTestHelper helper) {
        GameTestChecks.diagonFinishesDyingAfterAReload(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_arrow", timeoutTicks = 200)
    public void arrowAtTheEdgeOfDiagonHits(GameTestHelper helper) {
        GameTestChecks.arrowAtTheEdgeOfDiagonHits(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_attacks", timeoutTicks = 200)
    public void diagonRefusesTheOtherShapesAttacks(GameTestHelper helper) {
        GameTestChecks.diagonRefusesTheOtherShapesAttacks(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "diagon_glide", timeoutTicks = 260)
    public void diagonGlidesWithoutLeavingThePlatform(GameTestHelper helper) {
        GameTestChecks.diagonGlidesWithoutLeavingThePlatform(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_parts", timeoutTicks = 200)
    public void tentaclePartsPassDamageOnOnce(GameTestHelper helper) {
        GameTestChecks.tentaclePartsPassDamageOnOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_sword", timeoutTicks = 200)
    public void swordHitOnPartWorksLikeAHitOnTheMob(GameTestHelper helper) {
        GameTestChecks.swordHitOnPartWorksLikeAHitOnTheMob(helper, player(helper, "tentacleSword"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_shots", timeoutTicks = 200)
    public void shotsOnPartsHurtTheOwner(GameTestHelper helper) {
        GameTestChecks.shotsOnPartsHurtTheOwner(helper, player(helper, "tentacleShots"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_removal", timeoutTicks = 200)
    public void partsGoWithTheirOwner(GameTestHelper helper) {
        GameTestChecks.partsGoWithTheirOwner(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_emerge", timeoutTicks = 200)
    public void tentacleCannotBeHurtAsItBreaksOut(GameTestHelper helper) {
        GameTestChecks.tentacleCannotBeHurtAsItBreaksOut(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_slam", timeoutTicks = 200)
    public void tentacleSlamHitsOnlyItsStrip(GameTestHelper helper) {
        GameTestChecks.tentacleSlamHitsOnlyItsStrip(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_stuck", timeoutTicks = 200)
    public void stuckTentacleLiesInItsStripAndTakesMore(GameTestHelper helper) {
        GameTestChecks.stuckTentacleLiesInItsStripAndTakesMore(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_sever", timeoutTicks = 200)
    public void tentacleSubmergesOrIsSevered(GameTestHelper helper) {
        GameTestChecks.tentacleSubmergesOrIsSevered(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_lone", timeoutTicks = 200)
    public void loneTentaclePicksAPlayer(GameTestHelper helper) {
        GameTestChecks.loneTentaclePicksAPlayer(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_beam", timeoutTicks = 200)
    public void beamHitsATentaclePart(GameTestHelper helper) {
        GameTestChecks.beamHitsATentaclePart(helper, player(helper, "beamHitsATentaclePart"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_area", timeoutTicks = 200)
    public void areaPowersReachTheTipOfAStuckTentacle(GameTestHelper helper) {
        GameTestChecks.areaPowersReachTheTipOfAStuckTentacle(helper,
                player(helper, "areaPowersReachTheTipOfAStuckTentacle"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_shield", timeoutTicks = 200)
    public void raisedShieldStopsATentacleSlam(GameTestHelper helper) {
        GameTestChecks.raisedShieldStopsATentacleSlam(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "tentacle_portal", timeoutTicks = 200)
    public void nullVoidPortalLeavesATentacleAlone(GameTestHelper helper) {
        GameTestChecks.nullVoidPortalLeavesATentacleAlone(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void heartShrineStaysPutAndDies(GameTestHelper helper) {
        GameTestChecks.heartShrineStaysPutAndDies(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionsShipped(GameTestHelper helper) {
        MissionTestChecks.missionsShipped(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionsBrokenFileIsSkipped(GameTestHelper helper) {
        MissionTestChecks.missionsBrokenFileIsSkipped(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionKill(GameTestHelper helper) {
        MissionTestChecks.missionKill(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionBanish(GameTestHelper helper) {
        MissionTestChecks.missionBanish(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionCollect(GameTestHelper helper) {
        MissionTestChecks.missionCollect(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionPrisonBlock(GameTestHelper helper) {
        MissionTestChecks.missionPrisonBlock(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionTransformKill(GameTestHelper helper) {
        MissionTestChecks.missionTransformKill(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "mission_visit")
    public void missionVisit(GameTestHelper helper) {
        MissionTestChecks.missionVisit(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionRewardsOnlyOnce(GameTestHelper helper) {
        MissionTestChecks.missionRewardsOnlyOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionFullInventoryDrops(GameTestHelper helper) {
        MissionTestChecks.missionFullInventoryDrops(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionLimitOfThree(GameTestHelper helper) {
        MissionTestChecks.missionLimitOfThree(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionRequirementsAndCooldown(GameTestHelper helper) {
        MissionTestChecks.missionRequirementsAndCooldown(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionSaveAndLoad(GameTestHelper helper) {
        MissionTestChecks.missionSaveAndLoad(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionAwayFromPlumber(GameTestHelper helper) {
        MissionTestChecks.missionAwayFromPlumber(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionSharedAndFakeKills(GameTestHelper helper) {
        MissionTestChecks.missionSharedAndFakeKills(helper,
                player(helper, "missionSharedAndFakeKills"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void plumberKeepsOutOfTrouble(GameTestHelper helper) {
        MissionTestChecks.plumberKeepsOutOfTrouble(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plumber_post", timeoutTicks = 300)
    public void plumberStaysNearPost(GameTestHelper helper) {
        MissionTestChecks.plumberStaysNearPost(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plumber_outpost", timeoutTicks = 200)
    public void plumberOutpostHasOnePlumber(GameTestHelper helper) {
        MissionTestChecks.plumberOutpostHasOnePlumber(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionHelperSharesOwnMissions(GameTestHelper helper) {
        MissionTestChecks.missionHelperSharesOwnMissions(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "mission_reload")
    public void missionReloadClearsSelection(GameTestHelper helper) {
        MissionTestChecks.missionReloadClearsSelection(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionBadgeCannotDrop(GameTestHelper helper) {
        MissionTestChecks.missionBadgeCannotDrop(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "mission_reload")
    public void missionChangedObjectiveStartsAgain(GameTestHelper helper) {
        MissionTestChecks.missionChangedObjectiveStartsAgain(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "mission_reload")
    public void missionExactItemsBeforeTags(GameTestHelper helper) {
        MissionTestChecks.missionExactItemsBeforeTags(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void missionDeadPlayerRefused(GameTestHelper helper) {
        MissionTestChecks.missionDeadPlayerRefused(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "plumber_outpost_second", timeoutTicks = 200)
    public void plumberSecondChestBringsNoPlumber(GameTestHelper helper) {
        MissionTestChecks.plumberSecondChestBringsNoPlumber(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void plumberIgnoresOtherChests(GameTestHelper helper) {
        MissionTestChecks.plumberIgnoresOtherChests(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void plumberDataCoreLoot(GameTestHelper helper) {
        MissionTestChecks.plumberDataCoreLoot(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_flame")
    public void flameJetBurnsWhatIsAhead(GameTestHelper helper) {
        SecondPowerTestChecks.flameJetBurnsWhatIsAhead(helper, player(helper, "flameJetBurnsWha"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_flame_end")
    public void flameJetEndsWithTheFormAndInWater(GameTestHelper helper) {
        SecondPowerTestChecks.flameJetEndsWithTheFormAndInWater(helper,
                player(helper, "flameJetEndsWith"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_sweep")
    public void tailSweepHitsAllRound(GameTestHelper helper) {
        SecondPowerTestChecks.tailSweepHitsAllRound(helper, player(helper, "tailSweepHitsAll"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_stomp")
    public void stompThrowsWhatStandsNear(GameTestHelper helper) {
        SecondPowerTestChecks.stompThrowsWhatStandsNear(helper, player(helper, "stompThrowsWhatS"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_ice")
    public void iceBeamFreezesAndPutsOutFire(GameTestHelper helper) {
        SecondPowerTestChecks.iceBeamFreezesAndPutsOutFire(helper,
                player(helper, "iceBeamFreezesAn"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_seeds")
    public void seedBombsBurstWithoutBreaking(GameTestHelper helper) {
        SecondPowerTestChecks.seedBombsBurstWithoutBreaking(helper,
                player(helper, "seedBombsBurstWi"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_seeds_lost", timeoutTicks = 200)
    public void seedBombsThatNeverLandVanish(GameTestHelper helper) {
        SecondPowerTestChecks.seedBombsThatNeverLandVanish(helper,
                player(helper, "seedBombsThatNev"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_tornado")
    public void tornadoSpinSweepsAndThrows(GameTestHelper helper) {
        SecondPowerTestChecks.tornadoSpinSweepsAndThrows(helper,
                player(helper, "tornadoSpinSweep"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_tornado_end")
    public void tornadoSpinLeavesNothingBehind(GameTestHelper helper) {
        SecondPowerTestChecks.tornadoSpinLeavesNothingBehind(helper,
                player(helper, "tornadoSpinLeave"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_unshakable")
    public void unshakableMobsOnlyTakeDamage(GameTestHelper helper) {
        SecondPowerTestChecks.unshakableMobsOnlyTakeDamage(helper,
                player(helper, "unshakableMobsOn"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_leap")
    public void leapLandsOnce(GameTestHelper helper) {
        SecondPowerTestChecks.leapLandsOnce(helper, player(helper, "leapLander"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_leap_end")
    public void leapEndsCleanly(GameTestHelper helper) {
        SecondPowerTestChecks.leapEndsCleanly(helper, player(helper, "leapEnder"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_dive")
    public void diveBurstsOnWhatItMeets(GameTestHelper helper) {
        SecondPowerTestChecks.diveBurstsOnWhatItMeets(helper, player(helper, "diveBurster"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_dive_wall")
    public void diveStopsAtWallsAndRunsOut(GameTestHelper helper) {
        SecondPowerTestChecks.diveStopsAtWallsAndRunsOut(helper, player(helper, "diveWaller"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_shell")
    public void shellGuardTakesLittleAndThrowsBack(GameTestHelper helper) {
        SecondPowerTestChecks.shellGuardTakesLittleAndThrowsBack(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_shell_open")
    public void shellGuardOpensAndRolls(GameTestHelper helper) {
        SecondPowerTestChecks.shellGuardOpensAndRolls(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_climb")
    public void climbAndHideLosesMobs(GameTestHelper helper) {
        SecondPowerTestChecks.climbAndHideLosesMobs(helper, player(helper, "climbHider"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_slip")
    public void slipPastLetsHitsThrough(GameTestHelper helper) {
        SecondPowerTestChecks.slipPastLetsHitsThrough(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_magnet")
    public void magneticPullBringsMetal(GameTestHelper helper) {
        SecondPowerTestChecks.magneticPullBringsMetal(helper, player(helper, "magnetPuller"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_client")
    public void runningPowerReachesTheClient(GameTestHelper helper) {
        SecondPowerTestChecks.runningPowerReachesTheClient(helper, player(helper, "clientWatcher"),
                snapshot -> {
                    var buffer = new FriendlyByteBuf(Unpooled.buffer());
                    OmnitrixNetwork.encode(snapshot, buffer);
                    return OmnitrixNetwork.decode(buffer);
                });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_wired")
    public void everySecondPowerIsWired(GameTestHelper helper) {
        SecondPowerTestChecks.everySecondPowerIsWired(helper, player(helper, "everySecondPower"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_scan")
    public void scanningDoesNotAgeAPower(GameTestHelper helper) {
        SecondPowerTestChecks.scanningDoesNotAgeAPower(helper, player(helper, "scanningDoesNotA"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_heavy")
    public void heavyMobsKeepTheirOwnMotion(GameTestHelper helper) {
        SecondPowerTestChecks.heavyMobsKeepTheirOwnMotion(helper,
                player(helper, "heavyMobsKeepThe"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_ends_itself")
    public void aHitThatEndsAPowerStopsIt(GameTestHelper helper) {
        SecondPowerTestChecks.aHitThatEndsAPowerStopsIt(helper, player(helper, "aHitThatEndsAPow"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_wide")
    public void wideMobsAreReachedByTheirEdge(GameTestHelper helper) {
        SecondPowerTestChecks.wideMobsAreReachedByTheirEdge(helper,
                player(helper, "wideMobsAreReach"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_fail_safe")
    public void failSafeEndsARunningPower(GameTestHelper helper) {
        SecondPowerTestChecks.failSafeEndsARunningPower(helper, player(helper, "failSafeEndsARun"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_wall", timeoutTicks = 400)
    public void crystalWallStandsAndCrumbles(GameTestHelper helper) {
        SecondPowerTestChecks.crystalWallStandsAndCrumbles(helper, player(helper, "wallRaiser"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_wall_room")
    public void crystalWallNeedsRoom(GameTestHelper helper) {
        SecondPowerTestChecks.crystalWallNeedsRoom(helper, player(helper, "wallRoom"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_scent")
    public void scentTrackShowsWhatIsNear(GameTestHelper helper) {
        SecondPowerTestChecks.scentTrackShowsWhatIsNear(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_scare", timeoutTicks = 300)
    public void scareSendsMobsRunning(GameTestHelper helper) {
        SecondPowerTestChecks.scareSendsMobsRunning(helper, player(helper, "scareCaster"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_scare_players")
    public void scareDarkensOtherPlayers(GameTestHelper helper) {
        SecondPowerTestChecks.scareDarkensOtherPlayers(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_drone", timeoutTicks = 400)
    public void takeOverTurnsADrone(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverTurnsADrone(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_golem", timeoutTicks = 400)
    public void takeOverTurnsAGolem(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverTurnsAGolem(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_take_refused")
    public void takeOverRefusesOtherThings(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverRefusesOtherThings(helper, player(helper, "takeRefused"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_furnace")
    public void takeOverFinishesAFurnace(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverFinishesAFurnace(helper, player(helper, "furnaceTaker"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_recall")
    public void recallTakesTheClonesBack(GameTestHelper helper) {
        SecondPowerTestChecks.recallTakesTheClonesBack(helper, player(helper, "cloneRecaller"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_shot", timeoutTicks = 200)
    public void aShotWhileHiddenGivesHimAway(GameTestHelper helper) {
        SecondPowerTestChecks.aShotWhileHiddenGivesHimAway(helper, player(helper, "shotGiver"));
    }

    private static ServerPlayer player(GameTestHelper helper, String name) {
        return FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_wall_soil")
    public void crystalWallSparesSoil(GameTestHelper helper) {
        SecondPowerTestChecks.crystalWallSparesSoil(helper, player(helper, "crystalSoil"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_golem_grudge")
    public void takeOverDropsAnOldGrudge(GameTestHelper helper) {
        SecondPowerTestChecks.takeOverDropsAnOldGrudge(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_scare_grudge")
    public void scareKeepsNoGrudge(GameTestHelper helper) {
        SecondPowerTestChecks.scareKeepsNoGrudge(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "second_lent_effects")
    public void powersTakeBackOnlyTheirOwn(GameTestHelper helper) {
        SecondPowerTestChecks.powersTakeBackOnlyTheirOwn(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_needs_room_to_be_placed")
    public void rustbucketNeedsRoomToBePlaced(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketNeedsRoomToBePlaced(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_parts_follow_and_forward")
    public void rustbucketPartsFollowAndForward(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPartsFollowAndForward(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_blast_counts_once")
    public void rustbucketBlastCountsOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBlastCountsOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_becomes_a_wreck")
    public void rustbucketBecomesAWreck(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBecomesAWreck(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_saves_everything")
    public void rustbucketSavesEverything(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSavesEverything(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_owner_rules")
    public void rustbucketOwnerRules(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketOwnerRules(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_packs_only_when_empty")
    public void rustbucketPacksOnlyWhenEmpty(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPacksOnlyWhenEmpty(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_packs_once")
    public void rustbucketPacksOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPacksOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_ignores_hoppers")
    public void rustbucketIgnoresHoppers(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIgnoresHoppers(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_returns_from_the_void")
    public void rustbucketReturnsFromTheVoid(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketReturnsFromTheVoid(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_rests_across_a_gap")
    public void rustbucketRestsAcrossAGap(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketRestsAcrossAGap(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_leaves_no_parts")
    public void rustbucketLeavesNoParts(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketLeavesNoParts(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_ignores_fishing_rods")
    public void rustbucketIgnoresFishingRods(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIgnoresFishingRods(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_ignores_blasts")
    public void rustbucketIgnoresBlasts(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIgnoresBlasts(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_ignores_water")
    public void rustbucketIgnoresWater(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIgnoresWater(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_boxes_match_the_client")
    public void rustbucketBoxesMatchTheClient(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBoxesMatchTheClient(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_pierced_counts_once")
    public void rustbucketPiercedCountsOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPiercedCountsOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_forgets_another_dimension")
    public void rustbucketForgetsAnotherDimension(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketForgetsAnotherDimension(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_only_operators_bypass")
    public void rustbucketOnlyOperatorsBypass(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketOnlyOperatorsBypass(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_packs_when_weak")
    public void rustbucketPacksWhenWeak(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPacksWhenWeak(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_shares_storage")
    public void rustbucketSharesStorage(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSharesStorage(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_seats_every_form")
    public void rustbucketSeatsEveryForm(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSeatsEveryForm(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_ejects_a_giant")
    public void rustbucketEjectsAGiant(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketEjectsAGiant(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_keeps_rider_through_timeout")
    public void rustbucketKeepsRiderThroughTimeout(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsRiderThroughTimeout(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_exits_to_the_free_side")
    public void rustbucketExitsToTheFreeSide(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketExitsToTheFreeSide(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_shields_riders")
    public void rustbucketShieldsRiders(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketShieldsRiders(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_owner_takes_the_wheel")
    public void rustbucketOwnerTakesTheWheel(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketOwnerTakesTheWheel(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_stays_when_rider_leaves")
    public void rustbucketStaysWhenRiderLeaves(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStaysWhenRiderLeaves(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_reaches_its_speeds")
    public void rustbucketReachesItsSpeeds(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketReachesItsSpeeds(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_climbs_one_block")
    public void rustbucketClimbsOneBlockNotTwo(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketClimbsOneBlockNotTwo(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_nose_stops_at_a_wall")
    public void rustbucketNoseStopsAtAWall(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketNoseStopsAtAWall(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_wont_turn_into_a_wall")
    public void rustbucketWontTurnIntoAWall(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWontTurnIntoAWall(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_bridges_a_gap")
    public void rustbucketBridgesAGap(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBridgesAGap(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_server_accepts_driving")
    public void rustbucketServerAcceptsDriving(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketServerAcceptsDriving(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_server_rejects_speeding")
    public void rustbucketServerRejectsSpeeding(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketServerRejectsSpeeding(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_guest_cannot_move_it")
    public void rustbucketGuestCannotMoveIt(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketGuestCannotMoveIt(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_hands_over_at_speed")
    public void rustbucketHandsOverAtSpeed(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketHandsOverAtSpeed(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_wreck_cannot_be_driven")
    public void rustbucketWreckCannotBeDriven(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWreckCannotBeDriven(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_shoves_living_things")
    public void rustbucketShovesLivingThings(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketShovesLivingThings(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_blast_moves_no_driver")
    public void rustbucketBlastMovesNoDriver(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBlastMovesNoDriver(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_sprint_drains_energy")
    public void rustbucketSprintDrainsEnergy(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSprintDrainsEnergy(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_carries_no_mobs")
    public void rustbucketCarriesNoMobs(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCarriesNoMobs(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_wont_pack_a_rider")
    public void rustbucketWontPackARider(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWontPackARider(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_outlives_its_rider")
    public void rustbucketOutlivesItsRider(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketOutlivesItsRider(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_blast_over_riders")
    public void rustbucketBlastOverRidersCountsOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBlastOverRidersCountsOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_wreck_shields_nobody")
    public void rustbucketWreckShieldsNobody(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWreckShieldsNobody(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_ends_and_refuses_powers")
    public void rustbucketEndsAndRefusesPowers(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketEndsAndRefusesPowers(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_guest_cannot_open_storage")
    public void rustbucketGuestCannotOpenStorage(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketGuestCannotOpenStorage(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_riders_shoot_out")
    public void rustbucketRidersShootOut(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketRidersShootOut(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_low_ceiling")
    public void rustbucketExitsUnderALowCeiling(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketExitsUnderALowCeiling(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_boxed_in")
    public void rustbucketExitsWhenBoxedIn(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketExitsWhenBoxedIn(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_roof_over_nothing")
    public void rustbucketExitsToTheRoofOverNothing(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketExitsToTheRoofOverNothing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_paced_blows")
    public void rustbucketPacesRedirectedBlows(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPacesRedirectedBlows(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_wrecking_blast")
    public void rustbucketShieldsThroughItsWreckingBlast(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketShieldsThroughItsWreckingBlast(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_forbidden_hit")
    public void rustbucketIsNotChargedForAForbiddenHit(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIsNotChargedForAForbiddenHit(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_guests_out_when_locked")
    public void rustbucketPutsGuestsOutWhenLocked(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPutsGuestsOutWhenLocked(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_room_for_owner")
    public void rustbucketMakesRoomForTheOwner(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketMakesRoomForTheOwner(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_rider_fire")
    public void rustbucketKeepsRidersFromCatchingFire(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsRidersFromCatchingFire(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_server_stopping")
    public void rustbucketEmptiesBeforeTheServerStops(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketEmptiesBeforeTheServerStops(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_following_heading")
    public void rustbucketKeepsItsHeadingWhenFollowing(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsItsHeadingWhenFollowing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_slow_server")
    public void rustbucketKeepsUpWithASlowServer(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsUpWithASlowServer(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_takes_the_wheel")
    public void rustbucketTakesTheWheelWhereItIs(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketTakesTheWheelWhereItIs(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_falls_without_a_kick")
    public void rustbucketFallsWithoutAKick(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketFallsWithoutAKick(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_hovering")
    public void rustbucketStillFloatsWhenHovering(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStillFloatsWhenHovering(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_on_a_vehicle")
    public void rustbucketStandsOnAVehicle(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStandsOnAVehicle(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_driven_ground")
    public void rustbucketReturnsToDrivenGround(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketReturnsToDrivenGround(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_unloaded_ground", timeoutTicks = 4000)
    public void rustbucketReturnsToUnloadedGround(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketReturnsToUnloadedGround(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_through_blocks")
    public void rustbucketRefusesClaimsThroughBlocks(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketRefusesClaimsThroughBlocks(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_climb_air")
    public void rustbucketCannotClimbAir(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCannotClimbAir(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_left_in_mid_air")
    public void rustbucketFallsWhenLeftInMidAir(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketFallsWhenLeftInMidAir(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_against_a_ledge")
    public void rustbucketLandsAgainstALedge(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketLandsAgainstALedge(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_seats_turn")
    public void rustbucketSeatsTurnSmoothly(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSeatsTurnSmoothly(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_pvp_off")
    public void rustbucketSparesPlayersWithPvpOff(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSparesPlayersWithPvpOff(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_floats")
    public void rustbucketFloatsAndCrawls(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketFloatsAndCrawls(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_surfaces")
    public void rustbucketSurfacesFromBelow(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSurfacesFromBelow(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_bank")
    public void rustbucketDrivesOutUpABank(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketDrivesOutUpABank(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_lava")
    public void rustbucketBurnsInLava(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBurnsInLava(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_falls")
    public void rustbucketFallsHurtIt(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketFallsHurtIt(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_driven_falls")
    public void rustbucketDrivenFallsCountOnce(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketDrivenFallsCountOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_steps")
    public void rustbucketGoesDownStepsUnhurt(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketGoesDownStepsUnhurt(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_swim_up")
    public void rustbucketCannotSwimIntoTheAir(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCannotSwimIntoTheAir(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_missing_chunks")
    public void rustbucketHoldsAtMissingChunks(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketHoldsAtMissingChunks(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_border")
    public void rustbucketStopsAtTheBorder(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStopsAtTheBorder(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_portals")
    public void rustbucketStaysWholeInPortals(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStaysWholeInPortals(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_odd_blocks")
    public void rustbucketIsNotTrappedByOddBlocks(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketIsNotTrappedByOddBlocks(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_bushes")
    public void rustbucketKeepsBushesOffItsRiders(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsBushesOffItsRiders(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_freezing")
    public void rustbucketKeepsItsRidersFromFreezing(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketKeepsItsRidersFromFreezing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_lava_crossing")
    public void rustbucketCarriesRidersThroughLava(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCarriesRidersThroughLava(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_fire_rule")
    public void rustbucketPutsOutFireThatDoesNoDamage(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketPutsOutFireThatDoesNoDamage(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_lava_reload")
    public void rustbucketWaitsBetweenLavaHitsAcrossAReload(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWaitsBetweenLavaHitsAcrossAReload(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_lily_pads")
    public void rustbucketBreaksLilyPads(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketBreaksLilyPads(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_crash")
    public void rustbucketWrecksOnLandingUnderItsDriver(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWrecksOnLandingUnderItsDriver(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_refused_landing")
    public void rustbucketTakesBackARefusedLanding(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketTakesBackARefusedLanding(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_out_afloat")
    public void rustbucketLetsItsDriverOutAfloat(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketLetsItsDriverOutAfloat(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_burst")
    public void rustbucketSurfacesThroughABurstOfPackets(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketSurfacesThroughABurstOfPackets(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_cliff")
    public void rustbucketClimbsNoCliffFromBelow(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketClimbsNoCliffFromBelow(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_rests_afloat")
    public void rustbucketRestsAfloat(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketRestsAfloat(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_crawl")
    public void rustbucketCrawlsForItsServerToo(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketCrawlsForItsServerToo(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_assets")
    public void rustbucketAssetsMatchCode(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketAssetsMatchCode(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_stance")
    public void rustbucketStanceLeansWithTheGround(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStanceLeansWithTheGround(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_ease")
    public void rustbucketStanceEasesAndSnaps(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStanceEasesAndSnaps(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_lean_seats")
    public void rustbucketLeaningSeatsMatchTheModel(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketLeaningSeatsMatchTheModel(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_wheels")
    public void rustbucketWheelsRollAndSteer(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketWheelsRollAndSteer(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_thrusting")
    public void rustbucketThrustingFollowsTheEnergy(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketThrustingFollowsTheEnergy(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_stance_moves_nothing")
    public void rustbucketStanceMovesNothing(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketStanceMovesNothing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_hits_where_he_looks")
    public void rustbucketBeamHitsWhereHeLooks(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamHitsWhereHeLooks(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_spares_its_own")
    public void rustbucketBeamSparesItsOwn(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamSparesItsOwn(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_stops_at_blocks")
    public void rustbucketBeamStopsAtBlocks(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamStopsAtBlocks(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_has_a_range")
    public void rustbucketBeamHasARange(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamHasARange(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_is_paced")
    public void rustbucketBeamIsPaced(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamIsPaced(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_needs_a_working_vehicle")
    public void rustbucketBeamNeedsAWorkingVehicle(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamNeedsAWorkingVehicle(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_keys_are_the_drivers")
    public void rustbucketKeysAreTheDrivers(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketKeysAreTheDrivers(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_power_keys_are_sent_from_the_wheel")
    public void rustbucketPowerKeysAreSentFromTheWheel(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketPowerKeysAreSentFromTheWheel(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_hits_a_limb")
    public void rustbucketBeamHitsALimb(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamHitsALimb(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_and_other_rustbuckets")
    public void rustbucketBeamAndOtherRustbuckets(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamAndOtherRustbuckets(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_weapon_flags_clear")
    public void rustbucketWeaponFlagsClear(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketWeaponFlagsClear(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_needs_thrusters")
    public void rustbucketRamNeedsThrusters(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamNeedsThrusters(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_grows_with_speed")
    public void rustbucketRamGrowsWithSpeed(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamGrowsWithSpeed(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_hits_once_a_second")
    public void rustbucketRamHitsOnceASecond(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamHitsOnceASecond(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_only_going_forwards")
    public void rustbucketRamOnlyGoingForwards(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamOnlyGoingForwards(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_takes_no_claimed_speed")
    public void rustbucketRamTakesNoClaimedSpeed(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamTakesNoClaimedSpeed(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_spares_friends")
    public void rustbucketRamSparesFriends(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamSparesFriends(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_throws_aside")
    public void rustbucketRamThrowsAside(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamThrowsAside(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_counts_a_boss_once")
    public void rustbucketRamCountsABossOnce(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamCountsABossOnce(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_kills_count_for_the_driver")
    public void rustbucketKillsCountForTheDriver(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketKillsCountForTheDriver(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_weapons_are_no_alien_punch")
    public void rustbucketWeaponsAreNoAlienPunch(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketWeaponsAreNoAlienPunch(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_weapons_break_nothing")
    public void rustbucketWeaponsBreakNothing(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketWeaponsBreakNothing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_spares_mounts")
    public void rustbucketBeamSparesMounts(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamSparesMounts(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_spares_mounts")
    public void rustbucketRamSparesMounts(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamSparesMounts(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_passes_spared_players")
    public void rustbucketBeamPassesSparedPlayers(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamPassesSparedPlayers(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_ram_needs_its_run_lit")
    public void rustbucketRamNeedsItsRunLit(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketRamNeedsItsRunLit(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_follows_the_lean_nose_up")
    public void rustbucketBeamFollowsTheLeanNoseUp(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamFollowsTheLeanNoseUp(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_follows_the_lean_nose_down")
    public void rustbucketBeamFollowsTheLeanNoseDown(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamFollowsTheLeanNoseDown(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_follows_the_lean_on_its_side")
    public void rustbucketBeamFollowsTheLeanOnItsSide(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamFollowsTheLeanOnItsSide(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_fires_beside_a_wall")
    public void rustbucketBeamFiresBesideAWall(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamFiresBesideAWall(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_w_beam_loads_nothing")
    public void rustbucketBeamLoadsNothing(GameTestHelper helper) {
        RustbucketWeaponTestChecks.rustbucketBeamLoadsNothing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_needs_the_pod")
    public void rustbucketMissileNeedsThePod(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileNeedsThePod(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "adv_guide")
    public void readingTheGuideDoesYourHomework(GameTestHelper helper) {
        AdvancementTestChecks.readingTheGuideDoesYourHomework(helper,
                advancementPlayer(helper, "advGuide"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "adv_second")
    public void onlyASecondPowerThatWentOffIsDoubleTrouble(GameTestHelper helper) {
        AdvancementTestChecks.onlyASecondPowerThatWentOffIsDoubleTrouble(helper,
                advancementPlayer(helper, "advSecond"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "adv_waybig")
    public void onlyWayBigIsSkyHigh(GameTestHelper helper) {
        AdvancementTestChecks.onlyWayBigIsSkyHigh(helper, advancementPlayer(helper, "advWayBig"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "adv_hunters")
    public void defeatingTheHuntersCounts(GameTestHelper helper) {
        AdvancementTestChecks.defeatingTheHuntersCounts(helper,
                advancementPlayer(helper, "advHunters"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "adv_frogs")
    public void backToTheLabNeedsBothMutants(GameTestHelper helper) {
        AdvancementTestChecks.backToTheLabNeedsBothMutants(helper,
                advancementPlayer(helper, "advFrogs"), advancementPlayer(helper, "advBoth"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "adv_opener")
    public void insideJobNeedsTheKey(GameTestHelper helper) {
        AdvancementTestChecks.insideJobNeedsTheKey(helper, advancementPlayer(helper, "advOpener"),
                advancementPlayer(helper, "advLate"));
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "adv_missile")
    public void rustbucketMissileIsSpecialDelivery(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileIsSpecialDelivery(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_pod_fits")
    public void rustbucketMissilePodFits(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissilePodFits(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_homes_and_hits")
    public void rustbucketMissileHomesAndHits(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileHomesAndHits(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_homes_on_what_he_sees")
    public void rustbucketMissileHomesOnWhatHeSees(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileHomesOnWhatHeSees(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_homes_on_a_limb")
    public void rustbucketMissileHomesOnALimb(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileHomesOnALimb(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_blast")
    public void rustbucketMissileBlast(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileBlast(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_spares_its_riders")
    public void rustbucketMissileSparesItsRiders(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileSparesItsRiders(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_and_other_rustbuckets")
    public void rustbucketMissileAndOtherRustbuckets(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileAndOtherRustbuckets(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_breaks_nothing")
    public void rustbucketMissileBreaksNothing(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileBreaksNothing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_is_paced")
    public void rustbucketMissileIsPaced(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileIsPaced(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_starts_clear")
    public void rustbucketMissileStartsClear(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileStartsClear(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_judges_at_the_blast")
    public void rustbucketMissileJudgesAtTheBlast(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileJudgesAtTheBlast(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_follows_its_firer")
    public void rustbucketMissileFollowsItsFirer(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileFollowsItsFirer(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_wrecks_over_both_riders")
    public void rustbucketMissileWrecksOverBothRiders(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileWrecksOverBothRiders(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_sixsix_missile_wrecks_over_both_riders")
    public void rustbucketSixSixMissileWrecksOverBothRiders(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketSixSixMissileWrecksOverBothRiders(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_passes_over_the_untouchable")
    public void rustbucketMissilePassesOverTheUntouchable(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissilePassesOverTheUntouchable(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_spares_mounts")
    public void rustbucketMissileSparesMounts(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileSparesMounts(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_trips_nothing")
    public void rustbucketMissileTripsNothing(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileTripsNothing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_finds_its_firer_respawned")
    public void rustbucketMissileFindsItsFirerRespawned(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileFindsItsFirerRespawned(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_survives_a_save")
    public void rustbucketMissileSurvivesASave(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileSurvivesASave(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_flies_by_itself")
    public void rustbucketMissileFliesByItself(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileFliesByItself(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_m_loads_nothing")
    public void rustbucketMissileLoadsNothing(GameTestHelper helper) {
        RustbucketMissileTestChecks.rustbucketMissileLoadsNothing(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_inventory_key")
    public void rustbucketInventoryKeyPicksTheInventory(GameTestHelper helper) {
        RustbucketTestChecks.rustbucketInventoryKeyPicksTheInventory(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_feel_hud_reads")
    public void rustbucketHudReadsTheVehicle(GameTestHelper helper) {
        RustbucketFeelTestChecks.rustbucketHudReadsTheVehicle(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_feel_hud_clear")
    public void rustbucketHudKeepsClear(GameTestHelper helper) {
        RustbucketFeelTestChecks.rustbucketHudKeepsClear(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_feel_loops")
    public void rustbucketLoopsPlayOnlyWhenDriven(GameTestHelper helper) {
        RustbucketFeelTestChecks.rustbucketLoopsPlayOnlyWhenDriven(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_feel_camera")
    public void rustbucketCameraSitsBack(GameTestHelper helper) {
        RustbucketFeelTestChecks.rustbucketCameraSitsBack(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_content_recipes")
    public void rustbucketRecipesResolve(GameTestHelper helper) {
        RustbucketContentTestChecks.rustbucketRecipesResolve(helper);
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "rv_content_advancement")
    public void rustbucketAdvancementLoads(GameTestHelper helper) {
        RustbucketContentTestChecks.rustbucketAdvancementLoads(helper);
    }
}
