package com.warlonmhite.hempdustry.test;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import java.util.function.Consumer;

/**
 * Registers the game tests.
 *
 * <p>Since 1.21.5 a game test is <b>not</b> an annotated method any more: {@code @GameTest} is gone
 * and a test is a {@code Consumer<GameTestHelper>} in {@link BuiltInRegistries#TEST_FUNCTION} paired with a
 * {@code test_instance} JSON in the test mod's datapack, which is what names the structure, the
 * environment and the tick budget. That is vanilla's own system, so every loader runs the same tests:
 * each loader's test mod calls {@link #registerAll} while the game registers its content, and adds
 * any test of its own the same way. The tests stand in {@code hempdustry-gametest:empty}, an 8×8×8
 * structure of air shipped beside them, rather than a structure of one loader's.
 *
 * <p>So the wiring is: one entry here, one file under
 * {@code src/gametest/resources/data/hempdustry-gametest/test_instance/}. A JSON naming a function
 * nobody registered is a hard startup failure, and so, since {@link #register}, is a test registered
 * with no JSON beside it -- which used to be a test that silently never ran.
 *
 * <p><b>This list is branch-specific, and that is deliberate.</b> A feature branch adds its own
 * tests here and brings them along when it merges; nothing on this branch may reference a class
 * that only exists on another one, or the whole source set stops compiling.
 */
public final class HempdustryGameTests {
    public static final String NAMESPACE = "hempdustry-gametest";

    private HempdustryGameTests() {
    }

    /** Every test that runs on every loader. */
    public static void registerAll() {
        register("freshly_planted_crop_is_untrimmed", DefoliationGameTest::freshlyPlantedCropIsUntrimmed);
        register("trim_survives_growth_to_maturity", DefoliationGameTest::trimSurvivesGrowthToMaturity);
        register("every_leaf_taken_comes_off_the_harvest",
                DefoliationGameTest::everyLeafTakenComesOffTheHarvest);
        register("tall_grass_seed_pool_fires_once_per_plant",
                TallPlantLootGameTest::tallGrassSeedPoolFiresOncePerPlant);
        register("dry_screen_fills_and_yields_kief",
                SiftingBoxGameTest::dryScreenFillsAndYieldsKief);
        register("creeper_seeks_hemp_crop", CreeperSeeksHempGameTest::creeperSeeksHempCrop);
        register("ripe_hemp_draws_more_creepers", CreeperSeeksHempGameTest::ripeHempDrawsMoreCreepers);
        register("only_a_mob_drawn_to_hemp_seeks_it", CreeperSeeksHempGameTest::onlyAMobDrawnToHempSeeksIt);
        register("hemp_leaf_is_a_loom_pattern_item",
                BannerPatternGameTest::hempLeafIsALoomPatternItem);
        register("bar_cuts_into_nine_pieces", HashishBarGameTest::barCutsIntoNinePieces);
        register("broken_bar_drops_what_is_left", HashishBarGameTest::brokenBarDropsWhatIsLeft);
        register("hash_cutters_tag_resolves", HashishBarGameTest::hashCuttersTagResolves);
        register("rubbing_a_ripe_plant_sometimes_yields_charas",
                CharasGameTest::rubbingARipePlantSometimesYieldsCharas);
        register("rubbing_does_not_grant_the_trim_advancement",
                CharasGameTest::rubbingDoesNotGrantTheTrimAdvancement);
        register("ice_wash_needs_its_jacket", SiftingBoxGameTest::iceWashNeedsItsJacket);
        register("screen_refuses_a_mixed_load", SiftingBoxGameTest::screenRefusesAMixedLoad);
        register("a_refused_bucket_is_not_poured", SiftingBoxGameTest::aRefusedBucketIsNotPoured);
        register("a_full_box_settles_however_it_arrived", SiftingBoxGameTest::aFullBoxSettlesHoweverItArrived);
        register("the_shipped_sifting_recipes_are_todays", SiftingBoxGameTest::theShippedSiftingRecipesAreTodays);
        register("a_datapack_sifting_recipe_moves_the_box", SiftingBoxGameTest::aDatapackSiftingRecipeMovesTheBox);
        register("a_client_hears_the_boxs_batch", SiftingBoxSyncGameTest::aClientHearsTheBoxsBatch);
        register("vaporizer_bowl_returns_one_avb", VaporizerGameTest::vaporizerBowlReturnsOneAvb);
        register("vaporizer_refuses_two_buds", VaporizerGameTest::vaporizerRefusesTwoBuds);
        register("vaporizer_only_returns_what_grew_on_a_plant",
                VaporizerGameTest::vaporizerOnlyReturnsWhatGrewOnAPlant);
        register("vaporizer_bowl_on_a_full_inventory_drops_its_avb",
                VaporizerGameTest::vaporizerBowlOnAFullInventoryDropsItsAvb);
        register("scorched_hemp_counts_a_quarter", ScorchedHempGameTest::scorchedHempCountsAQuarter);
        register("scorched_hemp_holds_the_grade_down", ScorchedHempGameTest::scorchedHempHoldsTheGradeDown);
        register("all_scorched_batch_is_done_at_the_minimum",
                ScorchedHempGameTest::allScorchedBatchIsDoneAtTheMinimum);
        register("scorched_hemp_smelts_from_plant_only", ScorchedHempGameTest::scorchedHempSmeltsFromPlantOnly);
        register("one_rosin_fills_a_bong", ConcentrateGameTest::oneRosinFillsABong);
        register("moon_rock_packs_as_a_two_entry_bowl",
                ConcentrateGameTest::moonRockPacksAsATwoEntryBowl);
        register("moon_rocks_come_three_to_a_rosin", ConcentrateGameTest::moonRocksComeThreeToARosin);
        register("moon_rocks_average_their_buds_and_coats", ConcentrateGameTest::moonRocksAverageTheirBudsAndCoats);
        register("lava_heats_the_infuser", TagBackedBehaviourGameTest::lavaHeatsTheInfuser);
        register("shears_mine_hemp_leaves_fast", TagBackedBehaviourGameTest::shearsMineHempLeavesFast);
        register("storage_blocks_compost", TagBackedBehaviourGameTest::storageBlocksCompost);
        register("a_llama_wears_hemp_carpet", TagBackedBehaviourGameTest::aLlamaWearsHempCarpet);
        register("every_block_has_a_loot_table", TagBackedBehaviourGameTest::everyBlockHasALootTable);
        register("every_state_condition_names_its_blocks_properties", TagBackedBehaviourGameTest::everyStateConditionNamesItsBlocksProperties);
        register("potted_plants_and_crops_have_no_item", TagBackedBehaviourGameTest::pottedPlantsAndCropsHaveNoItem);
        register("creative_tab_populates", CreativeTabGameTest::creativeTabPopulates);
        register("every_string_is_read_by_the_game", LangGameTest::everyStringIsReadByTheGame);
        register("milk_is_poured_in_by_hand", InfuserPourGameTest::milkIsPouredInByHand);
        register("dispenser_pours_milk_and_keeps_the_bucket",
                InfuserPourGameTest::dispenserPoursMilkAndKeepsTheBucket);
        register("retired_slots_hand_back_their_items", InfuserPourGameTest::retiredSlotsHandBackTheirItems);
        register("a_pipe_pours_milk_into_an_empty_tub", InfuserPourGameTest::aPipePoursMilkIntoAnEmptyTub);
        register("another_recipes_milk_is_poured_with_no_bucket_back",
                InfuserPourGameTest::anotherRecipesMilkIsPouredWithNoBucketBack);
        register("every_coloured_bong_is_a_bong", GlassBongGameTest::everyColouredBongIsABong);
        register("every_packing_row_is_a_real_craft", ViewerGameTest::everyPackingRowIsARealCraft);
        register("a_removed_special_recipe_takes_its_rows", ViewerGameTest::aRemovedSpecialRecipeTakesItsRows);
        register("every_viewer_note_fits_its_page", ViewerGameTest::everyViewerNoteFitsItsPage);
        register("every_note_fits_a_panel_in_every_locale", ViewerGameTest::everyNoteFitsAPanelInEveryLocale);
        register("the_climate_pages_read_the_climate", ViewerGameTest::theClimatePagesReadTheClimate);
        register("every_recipe_of_ours_reaches_a_client", ViewerGameTest::everyRecipeOfOursReachesAClient);
        register("the_shipped_balance_is_the_built_in_one", BalanceGameTest::theShippedBalanceIsTheBuiltInOne);
        register("bong_stands_and_comes_back_whole", BongPlacementGameTest::bongStandsAndComesBackWhole);
        register("every_smokeable_is_drawn_not_clicked", DrawGameTest::everySmokeableIsDrawnNotClicked);
        register("growth_multiplier_scales_the_odds", CropGrowthGameTest::growthMultiplierScalesTheOdds);
        register("the_plant_keeps_its_light_record", IndoorGrowGameTest::thePlantKeepsItsLightRecord);
        register("light_is_read_off_the_block", IndoorGrowGameTest::lightIsReadOffTheBlock);
        register("grow_lamp_lights_when_powered", IndoorGrowGameTest::growLampLightsWhenPowered);
        register("grow_pot_feeds_and_is_spent", IndoorGrowGameTest::growPotFeedsAndIsSpent);
        register("hydro_tray_runs_on_its_pump", IndoorGrowGameTest::hydroTrayRunsOnItsPump);
        register("a_water_bucket_fills_a_tray", IndoorGrowGameTest::aWaterBucketFillsATray);
        register("hydro_tray_spends_a_level_per_plant", IndoorGrowGameTest::hydroTraySpendsALevelPerPlant);
        register("tagged_fertiliser_feeds_both_beds", IndoorGrowGameTest::taggedFertiliserFeedsBothBeds);
        register("a_tray_holds_nothing_in_the_nether", IndoorGrowGameTest::aTrayHoldsNothingInTheNether);
        register("industrial_hemp_is_a_field_crop", IndustrialHempGameTest::industrialHempIsAFieldCrop);
        register("industrial_hemp_harvests_stems_not_buds", IndustrialHempGameTest::industrialHempHarvestsStemsNotBuds);
        register("industrial_hemp_gives_schwag_and_is_never_stressed",
                IndustrialHempGameTest::industrialHempGivesSchwagAndIsNeverStressed);
        register("ditchweed_grows_beside_water", IndustrialHempGameTest::ditchweedGrowsBesideWater);
        register("ditchweed_grows_on_dry_open_ground", IndustrialHempGameTest::ditchweedGrowsOnDryOpenGround);
        register("ditchweed_finds_the_bank_of_a_wide_river", IndustrialHempGameTest::ditchweedFindsTheBankOfAWideRiver);
        register("warped_kush_grows_by_nether_rules", WarpedKushGameTest::warpedKushGrowsByNetherRules);
        register("warped_kush_harvest_and_its_mobs", WarpedKushGameTest::warpedKushHarvestAndItsMobs);
        register("warped_kush_stays_in_the_nether", WarpedKushGameTest::warpedKushStaysInTheNether);
        register("wild_warped_kush_grows_ripe", WarpedKushGameTest::wildWarpedKushGrowsRipe);
        register("crimson_hangs_from_the_canopy", CrimsonWeedGameTest::crimsonHangsFromTheCanopy);
        register("breaking_the_anchor_pays_once", CrimsonWeedGameTest::breakingTheAnchorPaysOnce);
        register("crimson_harvest_and_its_hoglins", CrimsonWeedGameTest::crimsonHarvestAndItsHoglins);
        register("crimson_stays_in_the_crimson_forest", CrimsonWeedGameTest::crimsonStaysInTheCrimsonForest);
        register("wild_crimson_grows_ripe", CrimsonWeedGameTest::wildCrimsonGrowsRipe);
        register("crimson_smokes_strength_and_gives_you_away", CrimsonWeedGameTest::crimsonSmokesStrengthAndGivesYouAway);
        register("ender_haze_grows_on_end_stone", EnderHazeGameTest::enderHazeGrowsOnEndStone);
        register("ender_haze_climbs_to_five", EnderHazeGameTest::enderHazeClimbsToFive);
        register("a_tray_holds_water_in_the_end", EnderHazeGameTest::aTrayHoldsWaterInTheEnd);
        register("ender_haze_lifts_you", EnderHazeGameTest::enderHazeLiftsYou);
        register("averted_gaze_blinds_an_enderman", EnderHazeGameTest::avertedGazeBlindsAnEnderman);
        register("harvesting_ender_haze_wakes_the_neighbours", EnderHazeGameTest::harvestingEnderHazeWakesTheNeighbours);
        register("ender_haze_harvest", EnderHazeGameTest::enderHazeHarvest);
        register("ender_haze_stays_in_the_end", EnderHazeGameTest::enderHazeStaysInTheEnd);
        register("wild_ender_haze_grows_ripe", EnderHazeGameTest::wildEnderHazeGrowsRipe);
        register("a_wild_plant_loads_without_a_warning", WildPlantChunkGameTest::aWildPlantLoadsWithoutAWarning);
        register("a_wild_plant_fits_a_gap_of_its_own_height", WildPlantChunkGameTest::aWildPlantFitsAGapOfItsOwnHeight);
        register("a_wild_patch_starts_under_the_canopy", WildPlantChunkGameTest::aWildPatchStartsUnderTheCanopy);
        register("light_and_pot_change_the_harvest", IndoorGrowGameTest::lightAndPotChangeTheHarvest);
        register("a_pipe_fills_a_hydro_tray", IndoorGrowGameTest::aPipeFillsAHydroTray);
        register("a_pipe_waters_a_grow_pot", IndoorGrowGameTest::aPipeWatersAGrowPot);
        register("a_bed_keeps_what_a_pipe_paid", IndoorGrowGameTest::aBedKeepsWhatAPipePaid);
        register("a_pipe_laid_first_finds_a_tray_and_a_pot", IndoorGrowGameTest::aPipeLaidFirstFindsATrayAndAPot);
        register("stress_has_more_causes_than_light", PlantStressGameTest::stressHasMoreCausesThanLight);
        register("the_stress_and_bone_meal_odds_are_data", PlantStressGameTest::theStressAndBoneMealOddsAreData);
        register("plant_stress_can_be_switched_off", PlantStressGameTest::plantStressCanBeSwitchedOff);
        register("a_bee_step_is_a_growth_step", PlantStressGameTest::aBeeStepIsAGrowthStep);
        register("a_pot_takes_one_bottle", PlantStressGameTest::aPotTakesOneBottle);
        register("a_dispenser_waters_a_pot", PlantStressGameTest::aDispenserWatersAPot);
        register("a_plants_resistance_scales_its_stress", PlantStressGameTest::aPlantsResistanceScalesItsStress);
        register("beldia_grows_on_watered_sand", BeldiaGameTest::beldiaGrowsOnWateredSand);
        register("beldia_harvests_leafy_and_sifts_double", BeldiaGameTest::beldiaHarvestsLeafyAndSiftsDouble);
        register("beldia_smokes_a_mirage", BeldiaGameTest::beldiaSmokesAMirage);
        register("beldia_stays_in_the_desert", BeldiaGameTest::beldiaStaysInTheDesert);
        register("wild_beldia_grows_ripe", BeldiaGameTest::wildBeldiaGrowsRipe);
        register("cherry_wine_plants_on_farmland", CherryWineGameTest::cherryWinePlantsOnFarmland);
        register("cherry_wine_smokes_cbd_only", CherryWineGameTest::cherryWineSmokesCbdOnly);
        register("cherry_wine_seeds_skip_the_grass", CherryWineGameTest::cherryWineSeedsSkipTheGrass);
        register("a_cherry_grove_camp_keeps_cherry_wine_seeds", CherryWineGameTest::aCherryGroveCampKeepsCherryWineSeeds);
        register("wild_cherry_wine_is_a_flower", CherryWineGameTest::wildCherryWineIsAFlower);
        register("it_doesnt_work_like_that", CherryWineGameTest::itDoesntWorkLikeThat);
        register("white_widow_grows_and_smokes", WhiteWidowGameTest::whiteWidowGrowsAndSmokes);
        register("white_widow_leaks_at_night", WhiteWidowGameTest::whiteWidowLeaksAtNight);
        register("every_growth_step_reads_the_leak", WhiteWidowGameTest::everyGrowthStepReadsTheLeak);
        register("a_daylight_detector_is_the_widows_timer", WhiteWidowGameTest::aDaylightDetectorIsTheWidowsTimer);
        register("wild_white_widow_keeps_the_eyeblossoms_hours", WhiteWidowGameTest::wildWhiteWidowKeepsTheEyeblossomsHours);
        register("white_widow_seeds_stay_in_the_pale_garden", WhiteWidowGameTest::whiteWidowSeedsStayInThePaleGarden);
        register("lights_out", WhiteWidowGameTest::lightsOut);
        register("lights_out_needs_a_night", WhiteWidowGameTest::lightsOutNeedsANight);
        register("dud_weed_plants_on_farmland", DudWeedGameTest::dudWeedPlantsOnFarmland);
        register("dud_weed_harvests_seeds", DudWeedGameTest::dudWeedHarvestsSeeds);
        register("dud_weed_smokes_nothing", DudWeedGameTest::dudWeedSmokesNothing);
        register("dud_weed_has_no_resin", DudWeedGameTest::dudWeedHasNoResin);
        register("dud_weed_shows_no_potency", DudWeedGameTest::dudWeedShowsNoPotency);
        register("industrial_hemp_sports_dud_weed", DudWeedGameTest::industrialHempSportsDudWeed);
        register("dud_weed_seeds_come_from_wrecks", DudWeedGameTest::dudWeedSeedsComeFromWrecks);
        register("damp_squib", DudWeedGameTest::dampSquib);
        register("echo_og_grows_on_sculk_in_the_dark", EchoOgGameTest::echoOgGrowsOnSculkInTheDark);
        register("light_stresses_echo_og", EchoOgGameTest::lightStressesEchoOg);
        register("experience_feeds_echo_og", EchoOgGameTest::experienceFeedsEchoOg);
        register("a_catalyst_charge_feeds_echo_og", EchoOgGameTest::aCatalystChargeFeedsEchoOg);
        register("echo_og_harvest_and_glow", EchoOgGameTest::echoOgHarvestAndGlow);
        register("echo_og_smokes_quiet", EchoOgGameTest::echoOgSmokesQuiet);
        register("hush_silences_your_body", EchoOgGameTest::hushSilencesYourBody);
        register("a_warden_smells_the_smoke", EchoOgGameTest::aWardenSmellsTheSmoke);
        register("echo_og_stays_in_the_city", EchoOgGameTest::echoOgStaysInTheCity);
        register("wild_echo_og_needs_a_city", EchoOgGameTest::wildEchoOgNeedsACity);
        register("maui_wowie_grows_under_water", MauiWowieGameTest::mauiWowieGrowsUnderWater);
        register("a_sponge_takes_maui_wowie", MauiWowieGameTest::aSpongeTakesMauiWowie);
        register("a_meadow_is_its_farmland", MauiWowieGameTest::aMeadowIsItsFarmland);
        register("the_sea_is_no_roof", MauiWowieGameTest::theSeaIsNoRoof);
        register("maui_wowie_harvest_is_lemon_hazes", MauiWowieGameTest::mauiWowieHarvestIsLemonHazes);
        register("maui_wowie_smokes_for_the_dive", MauiWowieGameTest::mauiWowieSmokesForTheDive);
        register("smoke_on_the_water", MauiWowieGameTest::smokeOnTheWater);
        register("maui_wowie_stays_in_the_warm_sea", MauiWowieGameTest::mauiWowieStaysInTheWarmSea);
        register("wild_maui_wowie_in_the_shallows", MauiWowieGameTest::wildMauiWowieInTheShallows);
        register("drowned_are_drawn_to_a_ripe_patch", MauiWowieGameTest::drownedAreDrawnToARipePatch);
        register("every_smoke_goes_out_under_water", SmokeUnderWaterGameTest::everySmokeGoesOutUnderWater);
        register("crop_loot_tables_validate_clean", SchwagGameTest::cropLootTablesValidateClean);
        register("healthy_plants_spoil_one_bud_in_fifty", SchwagGameTest::healthyPlantsSpoilOneBudInFifty);
        register("stressed_buds_spoil_one_by_one", SchwagGameTest::stressedBudsSpoilOneByOne);
        register("schwag_smokes_a_gamble", SchwagGameTest::schwagSmokesAGamble);
        register("schwag_is_half_a_bud", SchwagGameTest::schwagIsHalfABud);
        register("ruderalis_grows_where_the_sniffer_digs", RuderalisGameTest::ruderalisGrowsWhereTheSnifferDigs);
        register("ruderalis_harvests_seed_heavy", RuderalisGameTest::ruderalisHarvestsSeedHeavy);
        register("ruderalis_smokes_lucky", RuderalisGameTest::ruderalisSmokesLucky);
        register("ruderalis_is_only_ever_dug_up", RuderalisGameTest::ruderalisIsOnlyEverDugUp);
        register("wild_ruderalis_grows_ripe", RuderalisGameTest::wildRuderalisGrowsRipe);
        register("ruderalis_waits_out_the_dark", RuderalisGameTest::ruderalisWaitsOutTheDark);
        register("eating_grants_the_food_nodes", AdvancementGameTest::eatingGrantsTheFoodNodes);
        register("every_challenge_pays_experience", AdvancementGameTest::everyChallengePaysExperience);
        register("harvest_nodes_read_the_plant", AdvancementGameTest::harvestNodesReadThePlant);
        register("breaking_the_bed_harvests_the_plant_first",
                AdvancementGameTest::breakingTheBedHarvestsThePlantFirst);
        register("smoke_nodes_read_the_load", AdvancementGameTest::smokeNodesReadTheLoad);
        register("obtaining_grants_the_extraction_nodes", AdvancementGameTest::obtainingGrantsTheExtractionNodes);
        register("the_strain_hub_counts_every_strain", AdvancementGameTest::theStrainHubCountsEveryStrain);
        register("a_big_dose_buys_time_not_level", RebalanceGameTest::aBigDoseBuysTimeNotLevel);
        register("a_full_green_out_ends_the_high", RebalanceGameTest::aFullGreenOutEndsTheHigh);
        register("a_lowered_level_cap_still_buys_time", RebalanceGameTest::aLoweredLevelCapStillBuysTime);
        register("edibles_buy_time_not_level", RebalanceGameTest::ediblesBuyTimeNotLevel);
        register("edibles_last_as_long_as_the_server_says", RebalanceGameTest::ediblesLastAsLongAsTheServerSays);
        register("every_edible_onset_fills_its_window", RebalanceGameTest::everyEdibleOnsetFillsItsWindow);
        register("a_pending_edible_is_saved_with_the_player", RebalanceGameTest::aPendingEdibleIsSavedWithThePlayer);
        register("an_edible_kicks_in_with_debuffs_off", RebalanceGameTest::anEdibleKicksInWithDebuffsOff);
        register("a_pending_dose_lands_on_time", RebalanceGameTest::aPendingDoseLandsOnTime);
        register("a_bud_with_a_concentrate_reaches_three", RebalanceGameTest::aBudWithAConcentrateReachesThree);
        register("a_loaded_device_does_not_break_mid_bowl", RebalanceGameTest::aLoadedDeviceDoesNotBreakMidBowl);
        register("a_broken_config_is_left_alone", ConfigGameTest::aBrokenConfigIsLeftAlone);
        register("one_bad_value_costs_only_itself", ConfigGameTest::oneBadValueCostsOnlyItself);
        register("a_number_that_is_no_number_never_runs", ConfigGameTest::aNumberThatIsNoNumberNeverRuns);
        register("a_misspelled_key_is_named", ConfigGameTest::aMisspelledKeyIsNamed);
        register("the_old_client_section_is_clamped_quietly", ConfigGameTest::theOldClientSectionIsClampedQuietly);
        register("effects_off_means_no_green_out", ConfigGameTest::effectsOffMeansNoGreenOut);
        register("every_config_key_is_described_in_its_comment", ConfigGameTest::everyConfigKeyIsDescribedInItsComment);
        register("a_client_section_without_the_puff_switches_loads",
                ConfigGameTest::aClientSectionWithoutThePuffSwitchesLoads);
        register("a_world_section_without_plant_stress_loads", ConfigGameTest::aWorldSectionWithoutPlantStressLoads);
        register("a_loot_section_without_its_switches_loads", ConfigGameTest::aLootSectionWithoutItsSwitchesLoads);
        register("an_old_client_section_starts_the_client_file", ConfigGameTest::anOldClientSectionStartsTheClientFile);
        register("a_config_without_a_client_section_loads", ConfigGameTest::aConfigWithoutAClientSectionLoads);
        register("a_broken_client_file_is_left_alone", ConfigGameTest::aBrokenClientFileIsLeftAlone);
        register("inspect_tells_a_plants_facts", CommandGameTest::inspectTellsAPlantsFacts);
        register("inspect_loads_no_chunk", CommandGameTest::inspectLoadsNoChunk);
        register("config_tells_each_value_and_its_source", CommandGameTest::configTellsEachValueAndItsSource);
        register("the_start_up_line_names_only_what_differs", CommandGameTest::theStartUpLineNamesOnlyWhatDiffers);
        register("a_reload_says_when_the_viewers_go_stale", CommandGameTest::aReloadSaysWhenTheViewersGoStale);
        register("config_tells_a_game_rule_that_turns_a_switch_off", CommandGameTest::configTellsAGameRuleThatTurnsASwitchOff);
        register("the_game_rules_are_registered", GameRuleGameTest::theGameRulesAreRegistered);
        register("an_older_world_keeps_its_game_rules", GameRuleGameTest::anOlderWorldKeepsItsGameRules);
        register("the_config_and_the_game_rule_both_decide", GameRuleGameTest::theConfigAndTheGameRuleBothDecide);
        register("the_servers_timings_reach_what_a_client_shows", ServerSettingsGameTest::theServersTimingsReachWhatAClientShows);
        register("the_timings_pass_over_players_without_the_channel",
                ServerSettingsGameTest::theTimingsPassOverPlayersWithoutTheChannel);
        register("a_hemp_boat_does_not_stop_the_data_fixer", DataFixerGameTest::aHempBoatDoesNotStopTheDataFixer);
        register("one_bud_per_slot_is_the_dose", PackingGameTest::oneBudPerSlotIsTheDose);
        register("a_strain_reusing_items_keeps_the_tab_whole",
                DatapackStrainGameTest::aStrainReusingItemsKeepsTheTabWhole);
        register("a_broken_infuser_spills_its_batch", InfuserBreakGameTest::aBrokenInfuserSpillsItsBatch);
        register("a_mixed_batch_spills_each_chemotype_as_it_went_in", InfuserBreakGameTest::aMixedBatchSpillsEachChemotypeAsItWentIn);
        register("an_infuser_read_from_a_save_holds_no_more_than_its_batch",
                InfuserSaveGameTest::anInfuserReadFromASaveHoldsNoMoreThanItsBatch);
        register("the_machines_contents_are_upgraded", DataFixerGameTest::theMachinesContentsAreUpgraded);
        register("an_old_hemp_bed_loses_its_block_entity", DataFixerGameTest::anOldHempBedLosesItsBlockEntity);
        register("a_stash_jars_buds_are_upgraded", DataFixerGameTest::aStashJarsBudsAreUpgraded);
        register("every_value_of_ours_comes_back_from_1_20_1", DataFixerGameTest::everyValueOfOursComesBackFrom1201);
        register("the_machines_contents_come_back_from_1_20_1", DataFixerGameTest::theMachinesContentsComeBackFrom1201);
        register("a_carried_jar_comes_back_from_1_20_1", DataFixerGameTest::aCarriedJarComesBackFrom1201);
        register("a_beds_part_comes_back_from_1_20_1", DataFixerGameTest::aBedsPartComesBackFrom1201);
        register("hemp_fiber_repairs_the_outfit", TagBackedBehaviourGameTest::hempFiberRepairsTheOutfit);
        register("only_the_garments_take_a_trim", TagBackedBehaviourGameTest::onlyTheGarmentsTakeATrim);
        register("every_device_takes_unbreaking", TagBackedBehaviourGameTest::everyDeviceTakesUnbreaking);
        register("a_fluid_is_hot_by_its_temperature", TagBackedBehaviourGameTest::aFluidIsHotByItsTemperature);
        register("a_burner_is_asked_whether_it_burns", TagBackedBehaviourGameTest::aBurnerIsAskedWhetherItBurns);
        register("the_two_zero_api_still_answers", ApiBridgeGameTest::theTwoZeroApiStillAnswers);
        register("the_two_one_constructors_read_the_default_traits", ApiBridgeGameTest::theTwoOneConstructorsReadTheDefaultTraits);
        register("a_strain_with_no_id_smokes_like_its_twin", ApiBridgeGameTest::aStrainWithNoIdSmokesLikeItsTwin);
        register("a_hemp_bed_is_a_villagers_home", FurnitureGameTest::aHempBedIsAVillagersHome);
        register("the_bed_burns_the_wood_does_not", FurnitureGameTest::theBedBurnsTheWoodDoesNot);
        register("hempcrete_burns_no_longer_than_its_stems", FurnitureGameTest::hempcreteBurnsNoLongerThanItsStems);
        register("a_hemp_shelf_is_a_vanilla_shelf", FurnitureGameTest::aHempShelfIsAVanillaShelf);
        register("a_hemp_harness_fits_a_happy_ghast", FurnitureGameTest::aHempHarnessFitsAHappyGhast);
        register("hemp_turns_up_where_it_was_kept", LootGameTest::hempTurnsUpWhereItWasKept);
        register("each_loot_switch_takes_only_its_own", LootGameTest::eachLootSwitchTakesOnlyItsOwn);
        register("the_experiments_chests_hold_hemp_too", LootGameTest::theExperimentsChestsHoldHempToo);
        register("a_datapacks_chest_is_left_alone", LootGameTest::aDatapacksChestIsLeftAlone);
        register("a_ready_box_gives_its_batch", LootGameTest::aReadyBoxGivesItsBatch);
        register("a_named_machine_keeps_its_name", LootGameTest::aNamedMachineKeepsItsName);
        register("other_mods_chests_keep_their_places_seeds", LootGameTest::otherModsChestsKeepTheirPlacesSeeds);
        register("only_the_beanie_keeps_out_the_cold", HempOutfitGameTest::onlyTheBeanieKeepsOutTheCold);
        register("the_garments_take_dye_and_wash_out", HempOutfitGameTest::theGarmentsTakeDyeAndWashOut);
        register("a_full_outfit_eases_the_harsh_smoke", HempOutfitGameTest::aFullOutfitEasesTheHarshSmoke);
        register("the_press_pours_out_of_its_back", HempPressGameTest::thePressPoursOutOfItsBack);
        register("a_press_behind_another_presses_what_it_pours",
                HempPressGameTest::aPressBehindAnotherPressesWhatItPours);
        register("smoke_hangs_in_a_closed_room", HotboxGameTest::smokeHangsInAClosedRoom);
        register("a_way_out_opens_a_room", HotboxGameTest::aWayOutOpensARoom);
        register("an_open_door_clears_the_haze", HotboxGameTest::anOpenDoorClearsTheHaze);
        register("each_puff_keeps_its_colour", HotboxGameTest::eachPuffKeepsItsColour);
        register("a_bred_strains_smoke_goes_by_its_thc", HotboxGameTest::aBredStrainsSmokeGoesByItsThc);
        register("a_passive_high_leaves_the_high_alone", HotboxGameTest::aPassiveHighLeavesTheHighAlone);
        register("a_passive_high_is_rarely_good", HotboxGameTest::aPassiveHighIsRarelyGood);
        register("a_running_fan_keeps_a_room_clear", HotboxGameTest::aRunningFanKeepsARoomClear);
        register("smoke_drifts_down_a_fans_lane", HotboxGameTest::smokeDriftsDownAFansLane);
        register("the_hotbox_switches_turn_it_off", HotboxGameTest::theHotboxSwitchesTurnItOff);
        register("a_held_key_breaks_a_batch", HempBrakeGameTest::aHeldKeyBreaksABatch);
        register("a_few_stalks_break_by_hand_and_kinds_do_not_mix",
                HempBrakeGameTest::aFewStalksBreakByHandAndKindsDoNotMix);
        register("crouching_takes_the_stalks_back", HempBrakeGameTest::crouchingTakesTheStalksBack);
        register("a_hopper_and_pulses_work_the_brake", HempBrakeGameTest::aHopperAndPulsesWorkIt);
        register("a_broken_brake_loses_nothing", HempBrakeGameTest::aBrokenBrakeLosesNothing);
        register("a_bucket_and_four_lime_mix_four_batches", MortarTroughGameTest::aBucketAndFourLimeMixFourBatches);
        register("lime_makes_a_batch_go_further", MortarTroughGameTest::limeMakesABatchGoFurther);
        register("the_trough_refuses_half_a_batch_and_a_dry_one", MortarTroughGameTest::theTroughRefusesHalfABatchAndADryOne);
        register("a_dispenser_a_hopper_and_pulses_work_the_trough", MortarTroughGameTest::aDispenserAHopperAndPulsesWorkIt);
        register("a_pipe_fills_a_mortar_trough", MortarTroughGameTest::aPipeFillsATrough);
        register("no_two_recipes_take_the_same_ingredients",
                SweepGameTest::noTwoRecipesTakeTheSameIngredients);
        register("no_recipe_reads_a_stack_size", SweepGameTest::noRecipeReadsAStackSize);
        register("every_container_spills_when_broken", SweepGameTest::everyContainerSpillsWhenBroken);
        register("every_count_read_from_data_is_bounded", SweepGameTest::everyCountReadFromDataIsBounded);
        register("the_mechanical_crafter_makes_the_crafts_create_is_told_to_leave",
                SweepGameTest::theMechanicalCrafterMakesTheCraftsCreateIsToldToLeave);
        register("every_written_result_is_what_the_recipe_makes", SweepGameTest::everyWrittenResultIsWhatTheRecipeMakes);
        register("every_container_answers_pipes", SweepGameTest::everyContainerAnswersPipes);
        register("every_crop_is_listed_once", ModCropsGameTest::everyCropIsListedOnce);
        register("a_wild_plant_burns_as_a_flower", ModCropsGameTest::aWildPlantBurnsAsAFlower);
        register("every_crop_rolls_from_its_own_sheets", ModCropsGameTest::everyCropRollsFromItsOwnSheets);
        register("a_looted_bud_carries_its_strains_genetics", LootGeneticsGameTest::aLootedBudCarriesItsStrainsGenetics);
        register("a_strain_file_from_an_older_version_is_named", StrainOverridesGameTest::aStrainFileFromAnOlderVersionIsNamed);
        register("the_addon_events_reach_a_listener", AddonEventGameTest::theAddonEventsReachAListener);
        register("the_loader_names_itself_and_the_mods_version",
                PlatformGameTest::theLoaderNamesItselfAndTheModsVersion);
        register("every_block_entity_survives_a_save", SweepGameTest::everyBlockEntitySurvivesASave);
        register("every_stack_survives_a_save_and_the_wire",
                SweepGameTest::everyStackSurvivesASaveAndTheWire);
        register("every_tag_we_name_has_something_in_it",
                SweepGameTest::everyTagWeNameHasSomethingInIt);
        register("every_enchantable_item_takes_an_enchantment",
                SweepGameTest::everyEnchantableItemTakesAnEnchantment);
        register("every_building_piece_holds_like_vanillas", SweepGameTest::everyBuildingPieceHoldsLikeVanillas);
        register("every_building_piece_is_tagged_like_vanillas", SweepGameTest::everyBuildingPieceIsTaggedLikeVanillas);
        register("every_solid_block_is_a_roof", SweepGameTest::everySolidBlockIsARoof);
        register("every_plant_of_ours_washes_away", SweepGameTest::everyPlantOfOursWashesAway);
        register("no_loot_of_ours_decays_twice", SweepGameTest::noLootOfOursDecaysTwice);
        register("carry_on_never_lifts_a_plant", OtherModsGameTest::carryOnNeverLiftsAPlant);
        register("every_crop_and_seed_keeps_its_seasons", OtherModsGameTest::everyCropAndSeedKeepsItsSeasons);
        register("every_vanilla_tag_we_add_to_is_vanillas", SweepGameTest::everyVanillaTagWeAddToIsVanillas);
        register("every_sound_is_mono_and_on_disk", SweepGameTest::everySoundIsMonoAndOnDisk);
        register("the_frozen_surface_holds", FrozenSurfaceGameTest::theFrozenSurfaceHolds);
        register("old_data_still_loads", FrozenSurfaceGameTest::oldDataStillLoads);
        register("every_block_state_survives_a_tick_and_a_break",
                SweepGameTest::everyBlockStateSurvivesATickAndABreak);
        register("every_config_extreme_keeps_the_numbers_sane",
                SweepGameTest::everyConfigExtremeKeepsTheNumbersSane);
        register("the_written_rules_hold", SweepGameTest::theWrittenRulesHold);
        register("every_item_can_be_had_in_survival", SweepGameTest::everyItemCanBeHadInSurvival);
        register("every_tooltip_names_a_real_key", LangGameTest::everyTooltipNamesARealKey);
        register("every_translation_keeps_its_placeholders",
                LangGameTest::everyTranslationKeepsItsPlaceholders);
        register("hemp_takes_any_soil_in_vanillas_crop_tags", SoilTagsGameTest::hempTakesAnySoilInVanillasCropTags);
        register("a_hemp_bale_makes_a_footbag", FootbagGameTest::aHempBaleMakesAFootbag);
        register("four_twenty_is_a_time_marker", FourTwentyGameTest::fourTwentyIsATimeMarker);
        register("the_munchies_want_hunger_and_an_empty_stomach",
                FourTwentyGameTest::theMunchiesWantHungerAndAnEmptyStomach);
        register("a_green_out_softens_the_legs_while_it_slows", JellyLegsGameTest::aGreenOutSoftensTheLegsWhileItSlows);
        register("the_grow_climate_is_the_agreed_one", MildewGameTest::theGrowClimateIsTheAgreedOne);
        register("a_partial_grow_climate_loads", MildewGameTest::aPartialGrowClimateLoads);
        register("the_genetics_are_the_agreed_ones", GeneticsGameTest::theGeneticsAreTheAgreedOnes);
        register("a_partial_genetics_file_loads", GeneticsGameTest::aPartialGeneticsFileLoads);
        register("the_rules_read_the_genetics", GeneticsGameTest::theRulesReadTheGenetics);
        register("rules_without_a_world_read_their_threads_genetics", GeneticsGameTest::rulesWithoutAWorldReadTheirThreadsGenetics);
        register("mildew_follows_the_air", MildewGameTest::mildewFollowsTheAir);
        register("mildew_follows_the_damp", MildewGameTest::mildewFollowsTheDamp);
        register("water_and_trims_keep_mildew_off", MildewGameTest::waterAndTrimsKeepMildewOff);
        register("mildew_spreads_one_plant_at_a_time", MildewGameTest::mildewSpreadsOnePlantAtATime);
        register("strains_without_mildew_never_catch_it", MildewGameTest::strainsWithoutMildewNeverCatchIt);
        register("sulfur_gas_clears_and_prevents_mildew", MildewGameTest::sulfurGasClearsAndPreventsMildew);
        register("shears_clear_mildew_in_a_trim_window", MildewGameTest::shearsClearMildewInATrimWindow);
        register("mildew_resistance_scales_onset_and_spread", MildewGameTest::mildewResistanceScalesOnsetAndSpread);
        register("mildewed_buds_spoil_one_by_one", SchwagGameTest::mildewedBudsSpoilOneByOne);
        register("a_grow_fan_runs_on_redstone", GrowClimateGameTest::aGrowFanRunsOnRedstone);
        register("a_grow_fan_stirs_the_air_in_its_reach", GrowClimateGameTest::aGrowFanStirsTheAirInItsReach);
        register("a_plants_climate_line_reads_its_root", GrowClimateGameTest::aPlantsClimateLineReadsItsRoot);
        register("a_fans_puffs_draw_its_lane", GrowClimateGameTest::aFansPuffsDrawItsLane);
        register("the_wind_stops_at_three_quarters", GrowClimateGameTest::theWindStopsAtThreeQuarters);
        register("a_wall_stops_a_fans_wind", GrowClimateGameTest::aWallStopsAFansWind);
        register("a_block_cuts_only_its_own_line", GrowClimateGameTest::aBlockCutsOnlyItsOwnLine);
        register("a_fans_puffs_stop_where_its_wind_stops", GrowClimateGameTest::aFansPuffsStopWhereItsWindStops);
        register("the_wind_reads_every_block_state", GrowClimateGameTest::theWindReadsEveryBlockState);
        register("a_fan_thickens_the_stalk", GrowClimateGameTest::aFanThickensTheStalk);
        register("a_dehumidifier_dries_a_roofed_room", GrowClimateGameTest::aDehumidifierDriesARoofedRoom);
        register("a_dehumidifier_fills_from_the_plants_it_dries", GrowClimateGameTest::aDehumidifierFillsFromThePlantsItDries);
        register("a_dehumidifier_empties_as_a_cauldron_does", GrowClimateGameTest::aDehumidifierEmptiesAsACauldronDoes);
        register("a_pipe_takes_a_dehumidifiers_water", GrowClimateGameTest::aPipeTakesADehumidifiersWater);
        register("a_dispenser_with_shears_trims_hemp", GrowClimateGameTest::aDispenserWithShearsTrimsHemp);
        register("a_hygrometer_reads_the_air", GrowClimateGameTest::aHygrometerReadsTheAir);
        register("a_hygrometer_reads_the_plants_around_it", GrowClimateGameTest::aHygrometerReadsThePlantsAroundIt);
        register("a_slow_pipe_empties_a_dehumidifier", GrowClimateGameTest::aSlowPipeEmptiesADehumidifier);
        register("a_dehumidifier_keeps_what_a_pipe_left_of_a_level", GrowClimateGameTest::aDehumidifierKeepsWhatAPipeLeftOfALevel);
        register("a_slow_pipe_carries_a_dehumidifier_into_a_tray", GrowClimateGameTest::aSlowPipeCarriesADehumidifierIntoATray);
        register("a_uvc_lamp_lights_in_the_dark_only", UvcLampGameTest::aUvcLampLightsInTheDarkOnly);
        register("a_uvc_lamp_gives_no_light_and_is_no_roof", UvcLampGameTest::aUvcLampGivesNoLightAndIsNoRoof);
        register("a_lit_uvc_lamp_clears_mildew_in_the_dark", UvcLampGameTest::aLitUvcLampClearsMildewInTheDark);
        register("a_uvc_lamp_reaches_five_by_five_and_three_blocks_down", UvcLampGameTest::aUvcLampReachesFiveByFiveAndThreeBlocksDown);
        register("a_uvc_lamp_halves_mildews_onset_and_spread", UvcLampGameTest::aUvcLampHalvesMildewsOnsetAndSpread);
        register("the_nether_and_the_end_are_dark_at_every_hour", UvcLampGameTest::theNetherAndTheEndAreDarkAtEveryHour);
        register("every_outfit_comes_in_a_baby_size", BabyLayerGameTest::everyOutfitComesInABabySize);
        register("every_route_keeps_the_chemotype", ChemotypeGameTest::everyRouteKeepsTheChemotype);
        register("nine_leaves_make_a_block_of_their_kind", ChemotypeGameTest::nineLeavesMakeABlockOfTheirKind);
        register("crops_drop_their_chemotype", ChemotypeGameTest::cropsDropTheirChemotype);
        register("a_bowls_thc_is_weighed_by_chemotype", ChemotypeGameTest::aBowlsThcIsWeighedByChemotype);
        register("cbd_butter_and_a_mixed_sieve", ChemotypeGameTest::cbdButterAndAMixedSieve);
        register("every_plant_strain_smells_of_its_own_terpene", TerpeneGameTest::everyPlantStrainSmellsOfItsOwnTerpene);
        register("the_smoke_takes_the_terpenes_colour", TerpeneGameTest::theSmokeTakesTheTerpenesColour);
        register("a_plant_keeps_its_record_on_its_root", PotencyGameTest::aPlantKeepsItsRecordOnItsRoot);
        register("a_record_rolls_what_its_save_lacked_as_its_chunk_loads", PotencyGameTest::aRecordRollsWhatItsSaveLackedAsItsChunkLoads);
        register("a_record_made_by_a_chunks_save_leaves_the_chunk_alone", PotencyGameTest::aRecordMadeByAChunksSaveLeavesTheChunkAlone);
        register("a_record_away_from_any_live_chunk_lets_the_chunks_go", PotencyGameTest::aRecordAwayFromAnyLiveChunkLetsTheChunksGo);
        register("a_plant_rolls_its_band_from_its_strains_odds", PotencyGameTest::aPlantRollsItsBandFromItsStrainsOdds);
        register("the_harvest_carries_the_plants_band", PotencyGameTest::theHarvestCarriesThePlantsBand);
        register("the_band_moves_the_oven_the_bowl_and_the_craft", PotencyGameTest::theBandMovesTheOvenTheBowlAndTheCraft);
        register("a_band_buys_time_not_level", BandWorthGameTest::aBandBuysTimeNotLevel);
        register("the_strains_base_is_the_ovens_count", BandWorthGameTest::theStrainsBaseIsTheOvensCount);
        register("a_moon_rock_counts_its_band_once", BandWorthGameTest::aMoonRockCountsItsBandOnce);
        register("a_cbd_bowl_lasts_by_its_cbd", BandWorthGameTest::aCbdBowlLastsByItsCbd);
        register("a_default_never_costs_a_slot", StampedMatterGameTest::aDefaultNeverCostsASlot);
        register("a_stamped_block_picks_as_it_is", StampedMatterGameTest::aStampedBlockPicksAsItIs);
        register("bhang_refuses_hemp_without_thc_or_cbd", StampedMatterGameTest::bhangRefusesHempWithoutThcOrCbd);
        register("every_bud_scorches_by_its_own_recipe", StampedMatterGameTest::everyBudScorchesByItsOwnRecipe);
        register("every_leaf_scorches_by_its_chemotypes_recipe", StampedMatterGameTest::everyLeafScorchesByItsChemotypesRecipe);
        register("the_space_cake_carries_both_tiers", StampedMatterGameTest::theSpaceCakeCarriesBothTiers);
        register("the_ovens_comparator_reads_a_2_1_oven", StampedMatterGameTest::theOvensComparatorReadsA21Oven);
        register("a_jar_holds_its_capacity_last_in_first_out", StashJarGameTest::aJarHoldsItsCapacityLastInFirstOut);
        register("a_jar_counts_its_room_in_slots", StashJarGameTest::aJarCountsItsRoomInSlots);
        register("a_jar_takes_only_buds_and_schwag", StashJarGameTest::aJarTakesOnlyBudsAndSchwag);
        register("the_upgrade_keeps_the_stash", StashJarGameTest::theUpgradeKeepsTheStash);
        register("a_jar_always_drops_itself_whole", StashJarGameTest::aJarAlwaysDropsItselfWhole);
        register("a_jar_set_in_water_keeps_it", StashJarGameTest::aJarSetInWaterKeepsIt);
        register("the_comparator_reads_how_full_the_jar_is", StashJarGameTest::theComparatorReadsHowFullTheJarIs);
        register("hoppers_fill_and_empty_a_jar", StashJarGameTest::hoppersFillAndEmptyAJar);
        register("two_lookups_of_a_jar_roll_back_as_one", StashJarGameTest::twoLookupsOfAJarRollBackAsOne);
        register("the_fill_level_follows_the_stash", StashJarGameTest::theFillLevelFollowsTheStash);
        register("the_pieces_share_the_strains", StashJarGameTest::thePiecesShareTheStrains);
        register("a_strains_jar_colour_is_optional", StashJarGameTest::aStrainsJarColourIsOptional);
        register("a_placed_jar_takes_clicks_not_menus", StashJarGameTest::aPlacedJarTakesClicksNotMenus);
        register("a_jar_stands_where_it_was_put", StashJarGameTest::aJarStandsWhereItWasPut);
        register("a_jar_travels_light", StashJarGameTest::aJarTravelsLight);
        register("a_stack_of_jars_takes_no_clicks", StashJarGameTest::aStackOfJarsTakesNoClicks);
        register("a_jar_blends_each_strain_honestly", StashJarGameTest::aJarBlendsEachStrainHonestly);
        register("a_stash_read_from_data_holds_no_more_than_a_jar", StashJarGameTest::aStashReadFromDataHoldsNoMoreThanAJar);
        register("a_jars_nose_is_the_whole_jar", StashPuffGameTest::aJarsNoseIsTheWholeJar);
        register("an_opened_jar_puffs_for_everyone_near", StashPuffGameTest::anOpenedJarPuffsForEveryoneNear);
        register("a_hand_opening_a_jar_lifts_its_lid", StashPuffGameTest::aHandOpeningAJarLiftsItsLid);
        register("the_puff_switches_are_each_clients_own", StashPuffGameTest::thePuffSwitchesAreEachClientsOwn);
        register("christmas_is_vanillas_three_days", ChristmasGameTest::christmasIsVanillasThreeDays);
        register("pinene_is_any_ruderalis_in_the_jar", ChristmasGameTest::pineneIsAnyRuderalisInTheJar);
        register("a_pinene_jar_opens_festive_at_christmas", ChristmasGameTest::aPineneJarOpensFestiveAtChristmas);
        register("every_jar_item_is_wrapped_on_the_same_days", ChristmasGameTest::everyJarItemIsWrappedOnTheSameDays);
        register("the_tier_table_is_vanillas_luck_grammar", TierGameTest::theTierTableIsVanillasLuckGrammar);
        register("a_plant_rolls_its_gene_and_knows_its_ceiling", TierGameTest::aPlantRollsItsGeneAndKnowsItsCeiling);
        register("grow_luck_adds_up", TierGameTest::growLuckAddsUp);
        register("a_tray_pays_only_for_the_steps_it_worked", TierGameTest::aTrayPaysOnlyForTheStepsItWorked);
        register("the_open_sky_is_read_like_the_light", TierGameTest::theOpenSkyIsReadLikeTheLight);
        register("one_tier_roll_per_harvest", TierGameTest::oneTierRollPerHarvest);
        register("a_tier_buys_smoothness_and_length", TierGameTest::aTierBuysSmoothnessAndLength);
        register("the_tier_is_on_the_bud_and_not_in_butter", TierGameTest::theTierIsOnTheBudAndNotInButter);
        register("kief_and_hash_carry_their_batches_tier", TierGameTest::kiefAndHashCarryTheirBatchesTier);
        register("a_box_from_a_2_1_world_sifts_as_it_did_there", TierGameTest::aBoxFromA21WorldSiftsAsItDidThere);
        register("the_resistance_spread_is_the_agreed_table", ResistanceGameTest::theResistanceSpreadIsTheAgreedTable);
        register("every_strain_carries_its_resistance_profile", ResistanceGameTest::everyStrainCarriesItsResistanceProfile);
        register("a_plant_rolls_its_resistances_at_planting", ResistanceGameTest::aPlantRollsItsResistancesAtPlanting);
        register("the_resin_steps_are_the_agreed_table", ResinGameTest::theResinStepsAreTheAgreedTable);
        register("every_strain_carries_its_resin_sheet", ResinGameTest::everyStrainCarriesItsResinSheet);
        register("a_plant_rolls_its_resin_at_planting", ResinGameTest::aPlantRollsItsResinAtPlanting);
        register("a_harvest_hands_its_resin_to_the_buds", ResinGameTest::aHarvestHandsItsResinToTheBuds);
        register("a_buds_resin_moves_the_sieve", ResinGameTest::aBudsResinMovesTheSieve);
        register("a_plants_resin_moves_the_rub", ResinGameTest::aPlantsResinMovesTheRub);
        register("a_jar_blends_resin", ResinGameTest::aJarBlendsResin);
        register("every_block_of_a_plant_tells_its_true_age", OtherModsGameTest::everyBlockOfAPlantTellsItsTrueAge);
        register("every_block_of_a_plant_answers_bone_meal_as_its_root",
                OtherModsGameTest::everyBlockOfAPlantAnswersBoneMealAsItsRoot);
        register("only_the_root_is_the_root", OtherModsGameTest::onlyTheRootIsTheRoot);
        register("growing_asks_the_loader_and_tells_it", OtherModsGameTest::growingAsksTheLoaderAndTellsIt);
        register("every_crop_asks_the_loader_before_it_grows", OtherModsGameTest::everyCropAsksTheLoaderBeforeItGrows);
        register("a_plant_with_no_room_to_grow_tells_nobody_it_grew",
                OtherModsGameTest::aPlantWithNoRoomToGrowTellsNobodyItGrew);
        register("every_recipe_for_another_mod_waits_for_it", OtherModsGameTest::everyRecipeForAnotherModWaitsForIt);
        register("every_seed_a_villager_plants_stands_on_farmland",
                OtherModsGameTest::everySeedAVillagerPlantsStandsOnFarmland);
        register("every_recipe_for_another_mod_keeps_the_chemotype", OtherModsGameTest::everyRecipeForAnotherModKeepsTheChemotype);
        register("every_small_hook_for_another_mod_holds_ours", OtherModsGameTest::everySmallHookForAnotherModHoldsOurs);
        register("a_harvester_that_asks_for_drops_keeps_the_plants_genetics", OtherModsGameTest::aHarvesterThatAsksForDropsKeepsThePlantsGenetics);
        register("only_purple_kush_and_cherry_wine_are_flowers_to_other_mods", OtherModsGameTest::onlyPurpleKushAndCherryWineAreFlowersToOtherMods);
        register("a_biome_left_out_of_a_wild_home_grows_none_of_that_strain", OtherModsGameTest::aBiomeLeftOutOfAWildHomeGrowsNoneOfThatStrain);
        register("wild_ender_haze_leaves_other_mods_their_order", OtherModsGameTest::wildEnderHazeLeavesOtherModsTheirOrder);
        register("a_raw_growth_step_keeps_what_the_plant_went_through", RawWritesGameTest::aRawGrowthStepKeepsWhatThePlantWentThrough);
        register("a_raw_ripening_grows_the_whole_plant_and_eats_from_its_pot", RawWritesGameTest::aRawRipeningGrowsTheWholePlantAndEatsFromItsPot);
        register("a_raw_replant_starts_a_new_plant", RawWritesGameTest::aRawReplantStartsANewPlant);
        register("a_raw_write_above_the_root_leaves_the_plant_whole", RawWritesGameTest::aRawWriteAboveTheRootLeavesThePlantWhole);
        register("a_replanting_age_written_above_the_root_leaves_the_plant_whole", RawWritesGameTest::aReplantingAgeWrittenAboveTheRootLeavesThePlantWhole);
        register("a_replanting_age_written_on_the_root_starts_a_new_plant", RawWritesGameTest::aReplantingAgeWrittenOnTheRootStartsANewPlant);
        register("a_raw_write_above_the_root_leaves_no_record_there", RawWritesGameTest::aRawWriteAboveTheRootLeavesNoRecordThere);
        register("a_raised_age_written_above_the_root_grows_the_plant_from_its_root",
                RawWritesGameTest::aRaisedAgeWrittenAboveTheRootGrowsThePlantFromItsRoot);
        register("a_replanting_age_written_on_the_root_leaves_no_mildew",
                RawWritesGameTest::aReplantingAgeWrittenOnTheRootLeavesNoMildew);
        register("bone_meal_on_any_block_grows_the_plant_from_its_root",
                RawWritesGameTest::boneMealOnAnyBlockGrowsThePlantFromItsRoot);
        register("our_own_step_is_not_taken_for_a_raw_one", RawWritesGameTest::ourOwnStepIsNotTakenForARawOne);
        register("our_own_step_by_hand_is_not_taken_for_a_raw_one",
                RawWritesGameTest::ourOwnStepByHandIsNotTakenForARawOne);
        register("a_raw_replant_starts_a_new_ruderalis", RawWritesGameTest::aRawReplantStartsANewRuderalis);
        register("a_plant_taken_as_it_ripens_leaves_only_the_replanting",
                RawWritesGameTest::aPlantTakenAsItRipensLeavesOnlyTheReplanting);
        register("a_tick_handed_an_older_state_leaves_the_plant_as_it_stands", RawWritesGameTest::aTickHandedAnOlderStateLeavesThePlantAsItStands);
        register("a_top_a_farmer_reaps_brings_the_plant_down", TallPlantBreakGameTest::aTopAFarmerReapsBringsThePlantDown);
        register("a_top_a_harvester_cuts_brings_the_plant_down", TallPlantBreakGameTest::aTopAHarvesterCutsBringsThePlantDown);
        register("a_top_an_explosion_reaches_takes_the_root_as_the_explosion",
                TallPlantBreakGameTest::aTopAnExplosionReachesTakesTheRootAsTheExplosion);
        register("a_player_breaking_any_block_harvests_the_plant_once",
                TallPlantBreakGameTest::aPlayerBreakingAnyBlockHarvestsThePlantOnce);
        register("water_washes_the_plant_away_once", TallPlantBreakGameTest::waterWashesThePlantAwayOnce);
        register("a_fake_players_smoke_stays_with_it", FakePlayerUseGameTest::aFakePlayersSmokeStaysWithIt);
        register("a_player_with_no_connection_opens_a_jar", FakePlayerUseGameTest::aPlayerWithNoConnectionOpensAJar);
        register("loose_buds_lengthen_a_creepers_reach", StashSmellGameTest::looseBudsLengthenACreepersReach);
        register("only_a_bag_lets_the_smell_out", StashSmellGameTest::onlyABagLetsTheSmellOut);
        register("a_bag_is_read_wherever_it_keeps_its_buds", StashSmellGameTest::aBagIsReadWhereverItKeepsItsBuds);
        register("a_worn_bag_gives_its_buds_away", StashSmellGameTest::aWornBagGivesItsBudsAway);
        register("taking_buds_out_of_a_chest_lets_its_smell_out", StorageSmellGameTest::takingBudsOutOfAChestLetsItsSmellOut);
        register("only_a_hand_lets_storage_smell", StorageSmellGameTest::onlyAHandLetsStorageSmell);
        register("a_creeper_smells_buds_but_still_needs_to_see_them", StashSmellGameTest::aCreeperSmellsBudsButStillNeedsToSeeThem);
        register("an_opened_jars_pull_is_its_buds", StashSmellGameTest::anOpenedJarsPullIsItsBuds);
        register("only_an_opened_jar_draws_creepers", StashSmellGameTest::onlyAnOpenedJarDrawsCreepers);
        register("a_creeper_walks_to_an_opened_jar", StashSmellGameTest::aCreeperWalksToAnOpenedJar);
        register("only_a_mob_drawn_to_a_stash_smells_it", StashSmellGameTest::onlyAMobDrawnToAStashSmellsIt);
        register("a_reader_of_another_build_is_left_off", StashSmellGameTest::aReaderOfAnotherBuildIsLeftOff);
    }

    /** Registers {@code test} as {@code name}, which must have a {@code test_instance} JSON of its own. */
    public static void register(String name, Consumer<GameTestHelper> test) {
        if (HempdustryGameTests.class.getResource("/data/" + NAMESPACE + "/test_instance/" + name + ".json") == null) {
            throw new IllegalStateException("game test " + name + " has no test_instance JSON, so it would never run");
        }
        Registry.register(BuiltInRegistries.TEST_FUNCTION, Identifier.fromNamespaceAndPath(NAMESPACE, name), test);
    }
}
