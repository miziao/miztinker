package com.mizi.miztinker.modifier.register;

import com.csdy.tcondiadema.modifier.CommonDiademaModifier;
import com.csdy.tcondiadema.modifier.DiademaModifier;
import com.mizi.miztinker.miztinker;
import com.mizi.miztinker.modifier.diadema.DiademaRegister;
import com.mizi.miztinker.modifier.modifiers.*;
import com.mizi.miztinker.modifier.modifiers.base.*;
import com.mizi.miztinker.sounds.MiztinkerSounds;
import net.minecraftforge.fml.ModList;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.impl.NoLevelsModifier;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;
import slimeknights.tconstruct.library.modifiers.util.StaticModifier;


public class MiztinkerModifiers {
    public static final ModifierDeferredRegister MODIFIERS = ModifierDeferredRegister.create(miztinker.MODID);
    public static final StaticModifier<Ironman> IRONMAN = MODIFIERS.register("ironman", Ironman::new);

    //血液蝙蝠
    public static final StaticModifier<Blood_bat> BLOOD_BAT_STATIC_MODIFIER= ModList.get().isLoaded("vampirism") ? MODIFIERS.register("blood_bat",Blood_bat::new) : null;

    //永恒防晒霜
    public static final StaticModifier<EternalSunscreen> ETERNAL_SUNSCREEN_STATIC_MODIFIER= ModList.get().isLoaded("vampirism") ? MODIFIERS.register("eternalsunscreen",EternalSunscreen::new) : null;

    //德古拉之血
    public static final StaticModifier<DraculasBlood> DRACULAS_BLOOD_STATIC_MODIFIER= ModList.get().isLoaded("vampirism") ? MODIFIERS.register("draculasblood",DraculasBlood::new) : null;

    //永恒之血

    public static final StaticModifier<EternalBlood> ETERNAL_BLOOD_STATIC_MODIFIER= ModList.get().isLoaded("vampirism") ? MODIFIERS.register("eternalblood",EternalBlood::new) : null;

    //极巨化
    public static StaticModifier<Dynamax> DYNAMAX = MODIFIERS.register("dynamax", Dynamax::new);

    //极巨化
    public static final StaticModifier<Dynamax_armor> DYNAMAX_ARMOR = MODIFIERS.register("dynamax_armor", Dynamax_armor::new);

    public static final StaticModifier<Blood_Wing> BLOOD_WING_STATIC_MODIFIER= ModList.get().isLoaded("vampirism") ? MODIFIERS.register("blood_wing",Blood_Wing::new) : null;

    //蝎毒
    public static final StaticModifier<Venom> VENOM = MODIFIERS.register("venom", Venom::new);

    //毒素激活
    public static final StaticModifier<Venom_damage> VENOM_DAMAGE = MODIFIERS.register("venom_damage", Venom_damage::new);

    //氯
    public static final StaticModifier<Chlorine> CHLORINE = MODIFIERS.register("chlorine", Chlorine::new);

    //钠
    public static final StaticModifier<Sodium> SODIUM = MODIFIERS.register("sodium", Sodium::new);


    public static StaticModifier<XXkiller> XXKILLER = MODIFIERS.register("xxkiller", XXkiller::new);

    //飞行
    public static final StaticModifier<Fly> FLY = MODIFIERS.register("fly", Fly::new);

    // 更大
    public static final StaticModifier<Bigger> BIGGER = MODIFIERS.register("bigger", Bigger::new);


    public static final StaticModifier<Chlorophyte> CHLOROPHYTE_STATIC_MODIFIER = MODIFIERS.register("chlorophyte", Chlorophyte::new);

    //血液护盾
    public static final StaticModifier<BloodShield> BLOOD_SHIELD_STATIC_MODIFIER= ModList.get().isLoaded("vampirism") ? MODIFIERS.register("blood_shield",BloodShield::new) : null;

    //水龙之力
    public static final StaticModifier<Water_Power> WATER_POWER = MODIFIERS.register("water_power", Water_Power::new);

    //熔岩大爆弹!
    public static final StaticModifier<Lava_explosion> LAVA_EXPLOSION = MODIFIERS.register("lava_explosion", Lava_explosion::new);

    //mega极巨化磁性
    public static final StaticModifier<Mega_big_Magnetic> MEGA_BIG_MAGNETIC = MODIFIERS.register("mega_big_magnetic", Mega_big_Magnetic::new);

    //强化呼吸系统
    public static final StaticModifier<Strengthen_breathing> STRENGTHEN_BREATHING = MODIFIERS.register("strengthen_breathing", Strengthen_breathing::new);

    //饥渴进化
    public static final StaticModifier<Ravenous> RAVENOUS = MODIFIERS.register("ravenous", Ravenous::new);

    //狂暴
    public static final StaticModifier<Berserk> BERSERK = MODIFIERS.register("berserk", Berserk::new);

    //心脏掌握
    public static final StaticModifier<Grasp_Heart> GRASP_HEART = MODIFIERS.register("grasp_heart", Grasp_Heart::new);

    //骸骨障壁
    public static StaticModifier<Wall_of_Skeleton> WALL_OF_SKELETON  = ModList.get().isLoaded("irons_spellbooks") ? MODIFIERS.register("wall_of_skeleton",Wall_of_Skeleton::new) : null;
    //噬魂
    public static final StaticModifier<SoulEat> SOUL_EAT = MODIFIERS.register("souleat", SoulEat::new);

    //取消后腰
    public static final StaticModifier<SB_cancel> SB_CANCEL = MODIFIERS.register("sb_cancel", SB_cancel::new);


    public static final StaticModifier<Stredgeuniverse> STREDGEUNIVERSE_STATIC_MODIFIER= ModList.get().isLoaded("stredgeuniverse") ? MODIFIERS.register("stredgeuniverse",Stredgeuniverse::new) : null;

    public static final StaticModifier<Gatling_Sword> GATLING_SWORD_STATIC_MODIFIER= ModList.get().isLoaded("slashblade_addon") ? MODIFIERS.register("gatling_sword",Gatling_Sword::new) : null;

    //欺骗恶魔
    public static final StaticModifier<DeceiveDevil> DECEIVE_DEVIL = MODIFIERS.register("deceivedevil", DeceiveDevil::new);


    public static final StaticModifier<CircleSlash> CIRCLE_SLASH= ModList.get().isLoaded("slashblade") ? MODIFIERS.register("circleslash",CircleSlash::new) : null;

    //捕捉
    public static final StaticModifier<Capturin> CAPTURIN = MODIFIERS.register("capturin", Capturin::new);

    //龙贪
    public static final StaticModifier<Dragon_Greedy> DRAGON_GREEDY = MODIFIERS.register("dragon_greedy", Dragon_Greedy::new);

    //原子斩
    public static final StaticModifier<Atomslash> ATOMSLASH_STATIC_MODIFIER= ModList.get().isLoaded("slashblade") ? MODIFIERS.register("atomslash",Atomslash::new) : null;

    //便携式睡袋
    public static final StaticModifier<SleepInstant> SLEEP_INSTANT = MODIFIERS.register("sleepinstant", SleepInstant::new);

    //死神之眼
    public static final StaticModifier<Death_eye> DEATH_EYE = MODIFIERS.register("death_eye", Death_eye::new);

    //死神之眼
    public static final StaticModifier<Bfg2000 > BFG_2000 = MODIFIERS.register("bfg2000", Bfg2000 ::new);

    //灵魂汲取
    public static final StaticModifier<SoulDrain > SOULDRAIN = MODIFIERS.register("souldrain", SoulDrain ::new);

    //怨念爆破
    public static final StaticModifier<RetributionExplosion > RETRIBUTIONEXPLOSION = MODIFIERS.register("retributionexplosion", RetributionExplosion ::new);

    //动能冲击
    public static final StaticModifier<KineticAmplifier > KINETICAMPLIFIER = MODIFIERS.register("kineticamplifier", KineticAmplifier ::new);

    //动能冲击
    public static final StaticModifier<VexSummoner> VEX_SUMMONER_STATIC_MODIFIER= ModList.get().isLoaded("goety") ? MODIFIERS.register("vexsummoner",VexSummoner::new) : null;

    //动能冲击
    public static final StaticModifier<Entropy_Decay > ENTROPY_DECAY = MODIFIERS.register("entropy_decay", Entropy_Decay ::new);

    //空灵矿工
    public static final StaticModifier<EtherealMiner > ETHEREALMINER = MODIFIERS.register("etherealminer", EtherealMiner ::new);

    //细语
    public static final StaticModifier<Whispering > WHISPERING_STATIC_MODIFIER = MODIFIERS.register("whispering", Whispering ::new);

    //伊格尼斯领域
    public static final StaticModifier<IgnisterField > IGNISTER_FIELD_STATIC_MODIFIER = MODIFIERS.register("ignisterfield", IgnisterField ::new);

    //配重
    public static final StaticModifier<Configuration > configurationStaticModifier = MODIFIERS.register("configuration", Configuration ::new);


    //赤石
    public static final StaticModifier<Eatstone > EATSTONE_STATIC_MODIFIER = MODIFIERS.register("eatstone", Eatstone ::new);

    //赤石
    public static final StaticModifier<Emerald_splash > EMERALD_SPLASH_STATIC_MODIFIER = MODIFIERS.register("emerald_splash", Emerald_splash ::new);

    public static final StaticModifier<BaseToolMusic> DOOM_GUY =
            MODIFIERS.register("doom_guy", () -> new BaseToolMusic(() -> MiztinkerSounds.DOOM_GUY.get()));

    public static final StaticModifier<BaseToolMusic> ULTRAMAN =
            MODIFIERS.register("ultraman", () -> new BaseToolMusic(() -> MiztinkerSounds.ULTRAMAN.get()));

    public static final StaticModifier<BaseToolMusic> GUANYU =
            MODIFIERS.register("guanyu", () -> new BaseToolMusic(() -> MiztinkerSounds.GUANYU.get()));

    public static final StaticModifier<BaseToolMusic> KNIGHT_OF_NIGHT =
            MODIFIERS.register("knight_of_night", () -> new BaseToolMusic(() -> MiztinkerSounds.KNIGHT_OF_NIGHT.get()));

    public static StaticModifier<AwakenDoomGuy> awakenDoomGuyStaticModifier =MODIFIERS.register("awaken_doomguy", AwakenDoomGuy::new);

    public static final StaticModifier<AwakenUltraman> AWAKEN_ULTRAMAN_STATIC_MODIFIER= ModList.get().isLoaded("pehkui") ? MODIFIERS.register("awaken_ultraman",AwakenUltraman::new) : null;

    public static final StaticModifier<GreyMatter> GREY_MATTER_STATIC_MODIFIER= ModList.get().isLoaded("pehkui") ? MODIFIERS.register("greymatter",GreyMatter::new) : null;

    public static final StaticModifier<Ghostfreak> GHOSTFREAK = MODIFIERS.register("ghostfreak", Ghostfreak::new);
    public static final StaticModifier<Upchuck> UPCHUCK = ModList.get().isLoaded("pehkui") ? MODIFIERS.register("upchuck", Upchuck::new) : null;

    public static final StaticModifier<WoundEffectAttack > WOUND_EFFECT_ATTACK_STATIC_MODIFIER = MODIFIERS.register("woundeffectattack", WoundEffectAttack ::new);

    public static final StaticModifier<Tiga > TIGA_STATIC_MODIFIER = MODIFIERS.register("tiga", Tiga ::new);

    public static final StaticModifier<AntonBloodline > ANTON_BLOODLINE_STATIC_MODIFIER = MODIFIERS.register("antonbloodline", AntonBloodline ::new);

    public static final StaticModifier<EnchantedGold > ENCHANTED_GOLD_STATIC_MODIFIER = MODIFIERS.register("enchantedgold", EnchantedGold ::new);

    public static final StaticModifier<Plumber > PLUMBER_STATIC_MODIFIER = MODIFIERS.register("plumber", Plumber ::new);

    public static final StaticModifier<DamageReductionModifier> ALLOYING =
            MODIFIERS.register(
                    "alloying",
                    () -> new DamageReductionModifier(0.07f)
            );

    public static final StaticModifier<Hardened> HARDENED_STATIC_MODIFIER = MODIFIERS.register("hardened", Hardened::new);

    public static final StaticModifier<Infinitum> INFINITUM_STATIC_MODIFIER = MODIFIERS.register("infinitum", Infinitum::new);

    public static final StaticModifier<BlockingDamage> BLOCKING_DAMAGE_STATIC_MODIFIER = MODIFIERS.register("blockingdamage", BlockingDamage::new);

    public static final StaticModifier<BornOfStorm> BORN_OF_STORM_STATIC_MODIFIER = MODIFIERS.register("bronofstorm", BornOfStorm::new);

    public static final StaticModifier<SteelHowForged> STEEL_HOW_FORGED_STATIC_MODIFIER = MODIFIERS.register("steelhowforged", SteelHowForged::new);

    public static final StaticModifier<Astral> ASTRAL_STATIC_MODIFIER = MODIFIERS.register("astral", Astral::new);

    public static final StaticModifier<Elemental> ELEMENTAL_STATIC_MODIFIER = MODIFIERS.register("elemental", Elemental::new);

    public static final StaticModifier<Terrafirma> TERRAFIRMA_STATIC_MODIFIER = MODIFIERS.register("terrafirma", Terrafirma::new);

    public static StaticModifier<BloodMary> BLOODMARY_STATIC_MODIFIER = MODIFIERS.register("bloodmary", BloodMary::new);

    public static final StaticModifier<LifeSteal> LIFE_STEAL_STATIC_MODIFIER = MODIFIERS.register("life_steal", LifeSteal::new);

    public static final StaticModifier<LifeStealArmor> LIFE_STEAL_ARMOR_STATIC_MODIFIER = MODIFIERS.register("life_steal_armor", LifeStealArmor::new);

    public static final StaticModifier<TradeOff> TRADE_OFF_STATIC_MODIFIER = MODIFIERS.register("trade_off", TradeOff::new);

    public static final StaticModifier<HaoransCult> HAORANS_CULT_STATIC_MODIFIER = MODIFIERS.register("haorans_cult", HaoransCult::new);

    public static final StaticModifier<HellFire> HELL_FIRE_STATIC_MODIFIER = MODIFIERS.register("hell_fire", HellFire::new);

    public static final StaticModifier<MythicalPush> MYTHICAL_PUSH_STATIC_MODIFIER = MODIFIERS.register("mythical_push", MythicalPush::new);

    public static final StaticModifier<HellFireArmor> HELL_FIRE_ARMOR_STATIC_MODIFIER = MODIFIERS.register("hell_fire_armor", HellFireArmor::new);

    public static final StaticModifier<MythicalPushArmor> MYTHICAL_PUSH_ARMOR_STATIC_MODIFIER = MODIFIERS.register("mythical_push_armor", MythicalPushArmor::new);

    public static final StaticModifier<WizardFlight> WIZARD_FLIGHT_STATIC_MODIFIER = MODIFIERS.register("wizardflight", WizardFlight::new);

    public static final StaticModifier<ScorchedBone> SCORCHED_BONE_STATIC_MODIFIER = MODIFIERS.register("scorchedbone", ScorchedBone::new);

    public static final StaticModifier<TimeTyrant> TIME_TYRANT_STATIC_MODIFIER = MODIFIERS.register("timetyrant", TimeTyrant::new);

    public static final StaticModifier<Celestial_Aura> CELESTIAL_AURA_STATIC_MODIFIER = MODIFIERS.register("celestial_aura", Celestial_Aura::new);

    public static final StaticModifier<CelestialStrike> CELESTIAL_STRIKE_STATIC_MODIFIER = MODIFIERS.register("celestial_strike", CelestialStrike::new);

    public static final StaticModifier<LungsPast> LUNGS_PAST_STATIC_MODIFIER= ModList.get().isLoaded("vampirism") ? MODIFIERS.register("lungspast",LungsPast::new) : null;

    public static final StaticModifier<EMC_torrent> EMC_TORRENT_STATIC_MODIFIER= ModList.get().isLoaded("projecte") ? MODIFIERS.register("emc_torrent",EMC_torrent::new) : null;

    public static StaticModifier<TinkersCrown> TINKERSCROWN =  ModList.get().isLoaded("irons_spellbooks") ? MODIFIERS.register("tinkerscrown",TinkersCrown::new) : null;

    public static StaticModifier<LoveStone> LOVESTONE = MODIFIERS.register("lovestone", LoveStone::new);

    public static final StaticModifier<DamageModifier> SEVER = MODIFIERS.register("sever", () -> new DamageModifier(0.5F, 0));

    public static final StaticModifier<DamageModifier> VALET_TEIN = MODIFIERS.register("valet_tein", () -> new DamageModifier(0.0F, 100));

    public static final StaticModifier<Triple_Seven> TRIPLE_SEVEN_STATIC_MODIFIER = MODIFIERS.register("triple_seven", Triple_Seven::new);

    public static final StaticModifier<SlotMachine> SLOT_MACHINE = MODIFIERS.register("slot_machine", SlotMachine::new);

    public static final StaticModifier<EnderManSoul> ENDER_MAN_SOUL_STATIC_MODIFIER = MODIFIERS.register("ender_man_soul", EnderManSoul::new);

    public static final StaticModifier<UnDeadSoul> UN_DEAD_SOUL_STATIC_MODIFIER = MODIFIERS.register("undead_soul", UnDeadSoul::new);

    public static final StaticModifier<Derakkuma> DERAKKUMA_STATIC_MODIFIER = MODIFIERS.register("derakkuma", Derakkuma::new);

    public static final StaticModifier<Refill> REFILL_STATIC_MODIFIER = MODIFIERS.register("refill", Refill::new);

    public static final StaticModifier<AwakenKnight_of_Night> AWAKEN_KNIGHT_OF_NIGHT_STATIC_MODIFIER = MODIFIERS.register("awakenknight_of_night", AwakenKnight_of_Night::new);

    public static final StaticModifier<EZ_Constant> EZ_CONSTANT_STATIC_MODIFIER = MODIFIERS.register("ez_constant", EZ_Constant::new);

    public static final StaticModifier<GhostSoul> GHOST_SOUL_STATIC_MODIFIER = MODIFIERS.register("ghostsoul", GhostSoul::new);

    public static final StaticModifier<Agni> AGNI_STATIC_MODIFIER = MODIFIERS.register("agni", Agni::new);

    public static final StaticModifier<RainbowLife> RAINBOW_LIFE_STATIC_MODIFIER = MODIFIERS.register("rainbowlife", RainbowLife::new);

    public static final StaticModifier<FutureDiary> FUTURE_DIARY_STATIC_MODIFIER = MODIFIERS.register("futurediary", FutureDiary::new);

    public static final StaticModifier<DropFountain> DROP_FOUNTAIN_STATIC_MODIFIER = MODIFIERS.register("dropfountain", DropFountain::new);

    public static final StaticModifier<Flattening> FLATTENING_STATIC_MODIFIER = MODIFIERS.register("flattening", Flattening::new);

    public static final StaticModifier<OverHeal> OVER_HEAL_STATIC_MODIFIER = MODIFIERS.register("overheal", OverHeal::new);

    public static final StaticModifier<EntropyStrike> ENTROPY_STRIKE_STATIC_MODIFIER = MODIFIERS.register("entropystrike", EntropyStrike::new);

    public static final StaticModifier<SuperLollipop> SUPER_LOLLIPOP_STATIC_MODIFIER = MODIFIERS.register("superlollipop", SuperLollipop::new);

    public static final StaticModifier<Tasty> TASTY_STATIC_MODIFIER = MODIFIERS.register("tasty", Tasty::new);

    public static final StaticModifier<VoidImmunity> VOID_IMMUNITY_STATIC_MODIFIER = MODIFIERS.register("void_immunity", VoidImmunity::new);

    public static final StaticModifier<Ubbo_Sathla> UBBO_SATHLA_STATIC_MODIFIER = MODIFIERS.register("ubbo_sathla", Ubbo_Sathla::new);

    public static final StaticModifier<Death_Note> DEATH_NOTE_STATIC_MODIFIER = MODIFIERS.register("death_note", Death_Note::new);

    public static final StaticModifier<All_Perfect> ALL_PERFECT_STATIC_MODIFIER = MODIFIERS.register("all_perfect", All_Perfect::new);

    public static final StaticModifier<NoLevelsModifier> MERCY_STATIC_MODIFIER = MODIFIERS.register("mercy", NoLevelsModifier::new);

    public static final StaticModifier<AcidicBlood> ACIDIC_BLOOD_STATIC_MODIFIER = MODIFIERS.register("acidic_blood", AcidicBlood::new);

    public static final StaticModifier<Infested> INFESTED_STATIC_MODIFIER = MODIFIERS.register("infested", Infested::new);

    public static final StaticModifier<BaseCuttingModifier> MEPHISTO = MODIFIERS.register("mephisto", () -> new BaseCuttingModifier(0F,12));

    public static final StaticModifier<FireEater> FIRE_EATER_STATIC_MODIFIER = MODIFIERS.register("fire_eater", FireEater::new);

    public static final StaticModifier<FirstBlood> FIRST_BLOOD_STATIC_MODIFIER = MODIFIERS.register("first_blood", FirstBlood::new);

    public static final StaticModifier<Pulverize> PULVERIZE_STATIC_MODIFIER = MODIFIERS.register("pulverize", Pulverize::new);

    public static final StaticModifier<ItsLive> ITS_LIVE_STATIC_MODIFIER = MODIFIERS.register("its_live", ItsLive::new);

    public static final StaticModifier<Adaptation> ADAPTATION_STATIC_MODIFIER = MODIFIERS.register("adaptation", Adaptation::new);

    public static final StaticModifier<Neptune> NEPTUNE_STATIC_MODIFIER = MODIFIERS.register("neptune", Neptune::new);

    public static final StaticModifier<Death_Note_KingMode> DEATH_NOTE_KING_MODE_STATIC_MODIFIER = MODIFIERS.register("death_note_kingmode", Death_Note_KingMode::new);

    public static final StaticModifier<ExperienceLeakBeta> EXPERIENCE_LEAK_BETA_STATIC_MODIFIER = MODIFIERS.register("experience_leak_beta", ExperienceLeakBeta::new);

    public static final StaticModifier<ExperienceLeakGamma> EXPERIENCE_LEAK_GAMMA_STATIC_MODIFIER = MODIFIERS.register("experience_leak_gamma", ExperienceLeakGamma::new);


    public static final StaticModifier<LearningDevice> LEARNINGDEVICE = ModList.get().isLoaded("tinkerslevellingaddon") ? MODIFIERS.register("learningdevice", LearningDevice::new) : null ;

    public static final StaticModifier<BiomeScanner> BIOME_SCANNER_STATIC_MODIFIER = MODIFIERS.register("biomescanner", BiomeScanner::new);

    public static final StaticModifier<Energy_Overdose> ENERGY_OVERDOSE_STATIC_MODIFIER = MODIFIERS.register("energy_overdose", Energy_Overdose::new);

    public static final StaticModifier<Energy_Absorption> ENERGY_ABSORPTION_STATIC_MODIFIER = MODIFIERS.register("energy_absorption", Energy_Absorption::new);

    public static final StaticModifier<Old_Spiky> OLD_SPIKY_STATIC_MODIFIER = MODIFIERS.register("old_spiky", Old_Spiky::new);

    public static final StaticModifier<NBT_Microscope> NBT_MICROSCOPE_STATIC_MODIFIER = MODIFIERS.register("nbt_microscope", NBT_Microscope::new);

    public static final StaticModifier<Undone> UNDONE_STATIC_MODIFIER = MODIFIERS.register("undone", Undone::new);

    public static final StaticModifier<NotBelieve> NOT_BELIEVE_STATIC_MODIFIER = MODIFIERS.register("not_believe", NotBelieve::new);

    public static final StaticModifier<ExtraterrestrialForcesTetra> EXTRATERRESTRIAL_FORCES_TETRA_STATIC_MODIFIER = MODIFIERS.register("extraterrestrial_forces_tetra", ExtraterrestrialForcesTetra::new);

    public static final StaticModifier<Digitization> DIGITIZATION_STATIC_MODIFIER = MODIFIERS.register("digitization", Digitization::new);

    public static final StaticModifier<Command> COMMAND_STATIC_MODIFIER = MODIFIERS.register("command", Command::new);

    public static final StaticModifier<Happy_NewYear> HAPPY_NEW_YEAR_STATIC_MODIFIER = MODIFIERS.register("happy_newyear", Happy_NewYear::new);

    public static final StaticModifier<Extraterrestrial_Forces_Create> EXTRATERRESTRIAL_FORCES_CREATE_STATIC_MODIFIER = MODIFIERS.register("extraterrestrial_forces_create", Extraterrestrial_Forces_Create::new);

    public static final StaticModifier<NoLevelsModifier> ABYSS_MAW_STATIC_MODIFIER = MODIFIERS.register("abyss_maw", NoLevelsModifier::new);

    public static final StaticModifier<GiantKiller> GIANT_KILLER_STATIC_MODIFIER = MODIFIERS.register("giant_killer", GiantKiller::new);

    public static final StaticModifier<TrueMending> TRUE_MENDING_STATIC_MODIFIER = MODIFIERS.register("true_mending", TrueMending::new);

    public static final StaticModifier<FineSteel> FINE_STEEL_STATIC_MODIFIER = MODIFIERS.register("fine_steel", FineSteel::new);

    public static final StaticModifier<ViolentBlow> VIOLENT_BLOW_STATIC_MODIFIER = MODIFIERS.register("violent_blow", ViolentBlow::new);

    public static final StaticModifier<Metalfoes_Fusion> METALFOES_FUSION_STATIC_MODIFIER = MODIFIERS.register("metalfoes_fusion", Metalfoes_Fusion::new);

    public static final StaticModifier<Invert> INVERT_STATIC_MODIFIER = ModList.get().isLoaded("tinkerslevellingaddon") ? MODIFIERS.register("invert",Invert::new) : null;

    public static final StaticModifier<Randomizer_Launcher> RANDOMIZER_LAUNCHER_STATIC_MODIFIER = ModList.get().isLoaded("projecte") ? MODIFIERS.register("randomizer_launcher",Randomizer_Launcher::new) : null;

    public static final StaticModifier<Arcana> ARCANA_STATIC_MODIFIER = ModList.get().isLoaded("projecte") ? MODIFIERS.register("arcana",Arcana::new) : null;

    public static final StaticModifier<Double_Evolution_Pill> DOUBLE_EVOLUTION_PILL_STATIC_MODIFIER = ModList.get().isLoaded("tinkerslevellingaddon") ? MODIFIERS.register("double_evolution_pill",Double_Evolution_Pill::new) : null;

    public static final StaticModifier<Beta_Evolution_Pill> BETA_EVOLUTION_PILL_STATIC_MODIFIER = ModList.get().isLoaded("tinkerslevellingaddon") ? MODIFIERS.register("beta_evolution_pill",Beta_Evolution_Pill::new) : null;

    public static final StaticModifier<StructureScanner> STRUCTURE_SCANNER_STATIC_MODIFIER = MODIFIERS.register("structurescanner", StructureScanner::new);

    public static final StaticModifier<NoLevelsModifier> BEDROCK_DESTROYER = MODIFIERS.register("bedrock_destr0yer", NoLevelsModifier::new);

    public static final StaticModifier<Loli_Energy> LOLI_ENERGY_STATIC_MODIFIER = MODIFIERS.register("loli_energy", Loli_Energy::new);

    public static final StaticModifier<Lens_Miner> LENS_MINER_STATIC_MODIFIER= MODIFIERS.register("lens_miner", Lens_Miner::new);

    public static final StaticModifier<DurableOld> DURABLE_OLD_STATIC_MODIFIER= MODIFIERS.register("durable_old", DurableOld::new);

    public static final StaticModifier<FleshGrowth> FLESH_GROWTH_STATIC_MODIFIER= MODIFIERS.register("flesh_growth", FleshGrowth::new);

    public static final StaticModifier<Mending> MENDING_STATIC_MODIFIER= MODIFIERS.register("mending", Mending::new);

    public static final StaticModifier<ConvexLens> CONVEX_LENS_STATIC_MODIFIER= MODIFIERS.register("convex_lens", ConvexLens::new);

    public static final StaticModifier<Soulization> SOULIZATION_STATIC_MODIFIER= MODIFIERS.register("soulization", Soulization::new);

    public static final StaticModifier<ConcaveLens> CONCAVE_LENS_STATIC_MODIFIER= MODIFIERS.register("concave_lens", ConcaveLens::new);

    public static final StaticModifier<SoulEnergyMax> SOUL_ENERGY_MAX_STATIC_MODIFIER= MODIFIERS.register("soul_energy_max", SoulEnergyMax::new);

    public static final StaticModifier<Shoraidan> SHORAIDAN_STATIC_MODIFIER= MODIFIERS.register("shoraidan", Shoraidan::new);

    public static final StaticModifier<Soulization_Armor> SOULIZATION_ARMOR_STATIC_MODIFIER= MODIFIERS.register("soulization_armor", Soulization_Armor::new);

    public static final StaticModifier<FearThing> FEAR_THING_STATIC_MODIFIER= MODIFIERS.register("fear_thing", FearThing::new);

    public static final StaticModifier<Sandwich> SANDWICH_STATIC_MODIFIER= MODIFIERS.register("sandwich", Sandwich::new);

    public static final StaticModifier<SunGodUnification> SUN_GOD_UNIFICATION_STATIC_MODIFIER= MODIFIERS.register("sun_god_unification", SunGodUnification::new);

    public static final StaticModifier<OldKing> OLD_KING_STATIC_MODIFIER= MODIFIERS.register("old_king", OldKing::new);

    public static final StaticModifier<Longinus_Kai> LONGINUS_KAI_STATIC_MODIFIER= MODIFIERS.register("longinus_kai", Longinus_Kai::new);

    public static final StaticModifier<PrisonerSoul> PRISONER_SOUL_STATIC_MODIFIER= MODIFIERS.register("prisoner_soul", PrisonerSoul::new);

    public static final StaticModifier<BarrierForce> BARRIER_FORCE_STATIC_MODIFIER= MODIFIERS.register("barrier_force", BarrierForce::new);

    public static final StaticModifier<SummonerCore> SUMMONER_CORE_STATIC_MODIFIER= MODIFIERS.register("summoner_core", SummonerCore::new);

    public static final StaticModifier<PotOfAvarice> POT_OF_AVARICE_STATIC_MODIFIER= MODIFIERS.register("pot_of_avarice", PotOfAvarice::new);

    public static final StaticModifier<HolyProtection> HOLY_PROTECTION_STATIC_MODIFIER= MODIFIERS.register("holy_protection", HolyProtection::new);

    public static final StaticModifier<DivineCrossbow> DIVINE_CROSSBOW_STATIC_MODIFIER= MODIFIERS.register("divine_crossbow", DivineCrossbow::new);

    public static final StaticModifier<HadStomach> HAD_STOMACH_STATIC_MODIFIER= MODIFIERS.register("had_stomach", HadStomach::new);

    public static final StaticModifier<ColorModifier> COLOR_MODIFIER_STATIC_MODIFIER = MODIFIERS.register("color", ColorModifier::new);

    public static final StaticModifier<Chaining> CHAINING_STATIC_MODIFIER = MODIFIERS.register("chaining", Chaining::new);

    public static final StaticModifier<OldWritable> OLD_WRITABLE_STATIC_MODIFIER = MODIFIERS.register("old_writable", OldWritable::new);

    public static final StaticModifier<Terastal_Luck> TERASTAL_LUCK_STATIC_MODIFIER = MODIFIERS.register("terastal_luck", Terastal_Luck::new);

    public static final StaticModifier<NoLevelsModifier> COLOR1_MODIFIER_STATIC_MODIFIER = MODIFIERS.register("color1", NoLevelsModifier::new);

    public static final StaticModifier<NoLevelsModifier> AE86 = MODIFIERS.register("ae86", NoLevelsModifier::new);

    public static final StaticModifier<Kamui_eye> KAMUI_EYE_STATIC_MODIFIER = MODIFIERS.register("kamui_eye", Kamui_eye::new);

    public static final StaticModifier<SamuraiSweep> SAMURAI_SWEEP_STATIC_MODIFIER = MODIFIERS.register("samurai_sweep", SamuraiSweep::new);

    public static final StaticModifier<MoonSlasher> MOON_SLASHER_STATIC_MODIFIER = MODIFIERS.register("moon_slasher", MoonSlasher::new);

    public static final StaticModifier<AshesSlash> ASHES_SLASH_STATIC_MODIFIER = MODIFIERS.register("ashes_slash", AshesSlash::new);

    public static final StaticModifier<NoLevelsModifier> brick = MODIFIERS.register("brick", NoLevelsModifier::new);

    public static final StaticModifier<NoLevelsModifier> feralClaws = MODIFIERS.register("feral_claws", NoLevelsModifier::new);

    public static final StaticModifier<NoLevelsModifier> Insomnia = MODIFIERS.register("insomnia", NoLevelsModifier::new);

    public static final StaticModifier<NoLevelsModifier> guilty = MODIFIERS.register("guilty", NoLevelsModifier::new);

    public static final StaticModifier<Longer> LONGER_STATIC_MODIFIER = MODIFIERS.register("longer", Longer::new);

    public static final StaticModifier<KingdomCum> KINGDOM_CUM_STATIC_MODIFIER = MODIFIERS.register("kingdom_cum", KingdomCum::new);

    public static final StaticModifier<AirSolidify> AIR_SOLIDIFY_STATIC_MODIFIER = MODIFIERS.register("air_solidify", AirSolidify::new);

    public static final StaticModifier<SheepHeadlong> SHEEP_HEADLONG_STATIC_MODIFIER = MODIFIERS.register("sheep_headlong", SheepHeadlong::new);

    public static final StaticModifier<SearchBeacon> SEARCH_BEACON_STATIC_MODIFIER = MODIFIERS.register("search_beacon", SearchBeacon::new);

    public static final StaticModifier<JusticeJudgment> JUDGMENT_STATIC_MODIFIER = MODIFIERS.register("justice_judgment", JusticeJudgment::new);

    public static final StaticModifier<CleaveStarKai> CLEAVE_STAR_KAI_STATIC_MODIFIER = MODIFIERS.register("cleave_star_kai", CleaveStarKai::new);

    public static final StaticModifier<EchoingStrikesStart> ECHO_1 = MODIFIERS.register("echoing_1", () -> new EchoingStrikesStart(0));
    public static final StaticModifier<EchoingStrikesStart> ECHO_2 = MODIFIERS.register("echoing_2", () -> new EchoingStrikesStart(1));
    public static final StaticModifier<EchoingStrikesStart> ECHO_3 = MODIFIERS.register("echoing_3", () -> new EchoingStrikesStart(2));
    public static final StaticModifier<EchoingStrikesStart> ECHO_4 = MODIFIERS.register("echoing_4", () -> new EchoingStrikesStart(3));

    public static final StaticModifier<BiomeTerraformer> BIOME_TERRAFORMER_STATIC_MODIFIER = MODIFIERS.register("biome_terraformer", BiomeTerraformer::new);

    public static final StaticModifier<Jinkela> JINKELA_STATIC_MODIFIER = MODIFIERS.register("jinkela", Jinkela::new);

    public static final StaticModifier<MakeConcertedEfforts> MAKE_CONCERTED_EFFORTS_STATIC_MODIFIER = MODIFIERS.register("makeconcertedefforts", MakeConcertedEfforts::new);

    public static final StaticModifier<Trinity> TRINITY_STATIC_MODIFIER = MODIFIERS.register("trinity", Trinity::new);

    public static final StaticModifier<Scrap> scrap = MODIFIERS.register("scrap", Scrap::new);

    public static final StaticModifier<LifeStealing> LIFE_STEALING_STATIC_MODIFIER = MODIFIERS.register("life_stealing", LifeStealing::new);

    public static final StaticModifier<TrifoldEntity> TRIFOLD_ENTITY_STATIC_MODIFIER = MODIFIERS.register("trifold_entity", TrifoldEntity::new);

    public static final StaticModifier<TripleBlessing> TRIPLE_BLESSING_STATIC_MODIFIER = MODIFIERS.register("triple_blessing", TripleBlessing::new);

    public static final StaticModifier<SandShield> SAND_SHIELD_STATIC_MODIFIER = MODIFIERS.register("sand_shield", SandShield::new);

    public static final StaticModifier<DiamondBody> DIAMOND_BODY_STATIC_MODIFIER = MODIFIERS.register("diamond_body", DiamondBody::new);

    public static final StaticModifier<MagneticForce> MAGNETIC_FORCE_STATIC_MODIFIER = MODIFIERS.register("magnetic_force", MagneticForce::new);

    public static final StaticModifier<DiamondOfLife> DIAMOND_OF_LIFE_STATIC_MODIFIER = MODIFIERS.register("diamond_of_life", DiamondOfLife::new);

    public static final StaticModifier<FinalReturn> FINAL_RETURN_STATIC_MODIFIER= MODIFIERS.register("final_return", FinalReturn::new);

    public static final StaticModifier<Brittle_Bones> BRITTLE_BONES_STATIC_MODIFIER= MODIFIERS.register("brittle_bones", Brittle_Bones::new);

    public static final StaticModifier<SandBindingFuneral> SAND_BINDING_FUNERAL_STATIC_MODIFIER = MODIFIERS.register("sand_binding_funeral", SandBindingFuneral::new);

    public static final StaticModifier<NoLevelsModifier> No_suspicion_stomach = MODIFIERS.register("no_suspicion_stomach", NoLevelsModifier::new);

    public static final StaticModifier<AutosmeltIGuess> AUTOSMELT_I_GUESS_STATIC_MODIFIER = MODIFIERS.register("autosmelt_i_guess", AutosmeltIGuess::new);

    public static final StaticModifier<EquivalentArmor> EQUIVALENT_ARMOR_STATIC_MODIFIER = ModList.get().isLoaded("projecte") ? MODIFIERS.register("equivalent_armor", EquivalentArmor::new) : null;

    public static final StaticModifier<WishingYouProsperity> WISHING_YOU_PROSPERITY_STATIC_MODIFIER = MODIFIERS.register("wishing_you_prosperity", WishingYouProsperity::new);

    public static final StaticModifier<BloodStomach> BLOOD_STOMACH_STATIC_MODIFIER= ModList.get().isLoaded("vampirism") ? MODIFIERS.register("blood_stomach",BloodStomach::new) : null;

    public static final StaticModifier<LightningVortexSlash> LIGHTNING_VORTEX_SLASH_STATIC_MODIFIER= MODIFIERS.register("lightning_vortex_slash", LightningVortexSlash::new);

    public static final StaticModifier<SwordRiding> SWORD_RIDING_STATIC_MODIFIER = MODIFIERS.register("sword_riding", SwordRiding::new);

    public static final StaticModifier<WirelessCraftingGrid> WIRELESS_CRAFTING_GRID_STATIC_MODIFIER= ModList.get().isLoaded("refinedstorageaddons") ? MODIFIERS.register("wireless_crafting_grid",WirelessCraftingGrid::new) : null;

    public static final StaticModifier<WaterInjectedPork> WATER_INJECTED_PORK_STATIC_MODIFIER= MODIFIERS.register("water_injected_pork", WaterInjectedPork::new);

    public static final StaticModifier<Level_promotion> LEVEL_PROMOTION_STATIC_MODIFIER= MODIFIERS.register("level_promotion", Level_promotion::new);

    public static final StaticModifier<Extraterrestrial_Forces_Botania> EXTRATERRESTRIAL_FORCES_BOTANIA_STATIC_MODIFIER= MODIFIERS.register("extraterrestrial_forces_botania", Extraterrestrial_Forces_Botania::new);

    public static final StaticModifier<Real_souleat_realform> REAL_SOULEAT_REALFORM_STATIC_MODIFIER = MODIFIERS.register("real_souleat_realform", Real_souleat_realform::new);

    public static final StaticModifier<SRPHeal> SRP_HEAL_STATIC_MODIFIER= MODIFIERS.register("srp_heal", SRPHeal::new);

    public static final StaticModifier<BaseMaxHealthModifier> BASE_MAX_HEALTH_MODIFIER_STATIC_MODIFIER = MODIFIERS.register("srp_max_health",() -> new BaseMaxHealthModifier("base_max_health1",10));

    public static final StaticModifier<BaseMaxHealthModifier> ABYSSAL_PROTECTION = MODIFIERS.register("abyssal_protection",() -> new BaseMaxHealthModifier("base_max_health2",30));

    public static final StaticModifier<BaseMaxHealthModifier> HARCADIUM_ARMOR = MODIFIERS.register("harcadium_armor",() -> new BaseMaxHealthModifier("base_max_health3",60));

    public static final StaticModifier<BaseMaxHealthModifier> BED_ARMOR = MODIFIERS.register("bed_armor",() -> new BaseMaxHealthModifier("base_max_health4",1));

    public static final StaticModifier<MaliciouslySlandering> MALICIOUSLY_SLANDERING_STATIC_MODIFIER = MODIFIERS.register("maliciously_slandering", MaliciouslySlandering::new);

    public static final StaticModifier<TemporalAmplifier> TEMPORAL_AMPLIFIER_STATIC_MODIFIER = MODIFIERS.register("temporal_amplifier", TemporalAmplifier::new);

    public static final StaticModifier<WormAccumulation> WORM_ACCUMULATION_STATIC_MODIFIER = MODIFIERS.register("wormaccumulation", WormAccumulation::new);

    public static final StaticModifier<ScepterOfDivineSociety> SCEPTER_OF_DIVINE_SOCIETY_STATIC_MODIFIER = MODIFIERS.register("scepter_of_divine_society", ScepterOfDivineSociety::new);

    public static final StaticModifier<DiademaModifier> ONIMIKO_STATIC_MODIFIER =
            MODIFIERS.register("onimiko", CommonDiademaModifier.Create(DiademaRegister.ONIMIKO::get));

    public static final StaticModifier<DiademaModifier> TRINKETHATE =ModList.get().isLoaded("curios") ?
            MODIFIERS.register("trinket_hate_diadema", CommonDiademaModifier.Create(DiademaRegister.TRINKETHATE::get)): null;

    public static final StaticModifier<DiademaModifier> TANDEMPAPERBOMB =
            MODIFIERS.register("tandem_paper_bomb", CommonDiademaModifier.Create(DiademaRegister.TANDEMPAPERBOMB::get));

    public static final StaticModifier<DiademaModifier> BANSHOTENIN =
            MODIFIERS.register("banshotenin", CommonDiademaModifier.Create(DiademaRegister.BANSHOTENIN::get));

    public static final StaticModifier<DiademaModifier> HUNTERGAME =
            MODIFIERS.register("hunter_game", CommonDiademaModifier.Create(DiademaRegister.HUNTERGAME::get));

    public static final StaticModifier<DiademaModifier> RESPECT_PLAY =
            MODIFIERS.register("respect_play", CommonDiademaModifier.Create(DiademaRegister.RESPECT_PLAY::get));


    ///真实形态
    public static final StaticModifier<Real_souleat> REAL_SOULEAT_STATIC_MODIFIER =
            MODIFIERS.register(
                    "real_souleat",
                    () -> new Real_souleat(
                            "ten_thousand_souls",
                            MaterialVariantId.create(
                                    new MaterialId("miztinker", "nihilite_souls"),
                                    "default"
                            ),
                            "你的武器彻底吃饱了..."
                    )
            );

    public static final StaticModifier<Death_Note_King_RealForm> DEATH_NOTE_KING_REVEAL =
            MODIFIERS.register(
                    "death_note_king_realform",
                    () -> new Death_Note_King_RealForm(
                            "death_book",
                            MaterialVariantId.create(
                                    new MaterialId("miztinker", "death_book_king"),
                                    "default"
                            ),
                            "你已成功获得死神大王的力量..."
                    )
            );

}

