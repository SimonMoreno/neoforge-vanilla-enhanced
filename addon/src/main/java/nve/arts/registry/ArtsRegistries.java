package nve.arts.registry;

import io.redspace.ironsspellbooks.api.attribute.MagicPercentAttribute;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nve.arts.NveArts;
import nve.arts.block.ConjuredBlock;
import nve.arts.block.EarthSpikeBlock;
import nve.arts.effect.ArtsEffect;
import nve.arts.entity.ArtsField;
import nve.arts.entity.ElementBolt;
import nve.arts.entity.LampSpirit;
import nve.arts.item.IceBladeItem;
import nve.arts.item.WordlessTreatiseItem;
import nve.arts.spell.Spells;

import java.util.function.Supplier;

public final class ArtsRegistries {
    private ArtsRegistries() {}

    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, NveArts.MODID);
    public static final DeferredRegister<SchoolType> SCHOOLS = DeferredRegister.create(SchoolRegistry.SCHOOL_REGISTRY_KEY, NveArts.MODID);
    public static final DeferredRegister<AbstractSpell> SPELLS = DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, NveArts.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, NveArts.MODID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, NveArts.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NveArts.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NveArts.MODID);

    // ---- Atributos de las dos escuelas nuevas (mismo formato que los de Iron's) ----
    public static final DeferredHolder<Attribute, Attribute> EARTH_POWER = power("earth");
    public static final DeferredHolder<Attribute, Attribute> EARTH_RESIST = resist("earth");
    public static final DeferredHolder<Attribute, Attribute> WIND_POWER = power("wind");
    public static final DeferredHolder<Attribute, Attribute> WIND_RESIST = resist("wind");

    private static DeferredHolder<Attribute, Attribute> power(String s) {
        return ATTRIBUTES.register(s + "_spell_power", () -> new MagicPercentAttribute("attribute.nve_arts." + s + "_spell_power", 1.0D, -100, 100).setSyncable(true));
    }

    private static DeferredHolder<Attribute, Attribute> resist(String s) {
        return ATTRIBUTES.register(s + "_magic_resist", () -> new MagicPercentAttribute("attribute.nve_arts." + s + "_magic_resist", 1.0D, -100, 100).setSyncable(true));
    }

    public static final ResourceKey<DamageType> EARTH_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, NveArts.id("earth_magic"));
    public static final ResourceKey<DamageType> WIND_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, NveArts.id("wind_magic"));
    public static final TagKey<Item> EARTH_FOCUS = TagKey.create(Registries.ITEM, NveArts.id("earth_focus"));
    public static final TagKey<Item> WIND_FOCUS = TagKey.create(Registries.ITEM, NveArts.id("wind_focus"));

    // ---- Escuelas: la Tierra y el Viento (las otras cuatro de ataque ya existen en Iron's) ----
    public static final Supplier<SchoolType> EARTH = SCHOOLS.register("earth", () -> new SchoolType(
            NveArts.id("earth"), EARTH_FOCUS,
            Component.translatable("school.nve_arts.earth").withStyle(Style.EMPTY.withColor(0xC8A165)),
            EARTH_POWER, EARTH_RESIST,
            BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.ROOTED_DIRT_BREAK), EARTH_MAGIC));
    public static final Supplier<SchoolType> WIND = SCHOOLS.register("wind", () -> new SchoolType(
            NveArts.id("wind"), WIND_FOCUS,
            Component.translatable("school.nve_arts.wind").withStyle(Style.EMPTY.withColor(0xB9F2D6)),
            WIND_POWER, WIND_RESIST,
            BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.BREEZE_SHOOT), WIND_MAGIC));

    // ---- Efectos ----
    /** Empapado: base de la magia mixta (frío lo congela, rayo lo atraviesa, fuego lo vuelve vapor, tierra lo vuelve barro). */
    public static final DeferredHolder<MobEffect, MobEffect> SOAKED = EFFECTS.register("soaked", () -> new ArtsEffect(MobEffectCategory.NEUTRAL, 0x3F76E4, ArtsEffect.Kind.SOAKED));
    /** Atascado en barro: sin salto y muy lento. */
    public static final DeferredHolder<MobEffect, MobEffect> MIRED = EFFECTS.register("mired", () -> new ArtsEffect(MobEffectCategory.HARMFUL, 0x6B4A2B, ArtsEffect.Kind.MIRED)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, NveArts.id("mired"), -0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, NveArts.id("mired"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Congelado por completo: no se mueve. */
    public static final DeferredHolder<MobEffect, MobEffect> FROZEN = EFFECTS.register("frozen_solid", () -> new ArtsEffect(MobEffectCategory.HARMFUL, 0xBFEFFF, ArtsEffect.Kind.FROZEN)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, NveArts.id("frozen_solid"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, NveArts.id("frozen_solid"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_SPEED, NveArts.id("frozen_solid"), -0.8, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Atado por el viento. */
    public static final DeferredHolder<MobEffect, MobEffect> BOUND = EFFECTS.register("wind_bound", () -> new ArtsEffect(MobEffectCategory.HARMFUL, 0xB9F2D6, ArtsEffect.Kind.BOUND)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, NveArts.id("wind_bound"), -0.9, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.JUMP_STRENGTH, NveArts.id("wind_bound"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Paralizado por la electricidad (atraviesa el aura de combate: no la frena la armadura). */
    public static final DeferredHolder<MobEffect, MobEffect> PARALYZED = EFFECTS.register("paralyzed", () -> new ArtsEffect(MobEffectCategory.HARMFUL, 0xFFF25C, ArtsEffect.Kind.PARALYZED)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, NveArts.id("paralyzed"), -0.95, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_SPEED, NveArts.id("paralyzed"), -0.9, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Magia perturbada: no puede tomar forma ningún hechizo. */
    public static final DeferredHolder<MobEffect, MobEffect> DISTURBED = EFFECTS.register("disturbed", () -> new ArtsEffect(MobEffectCategory.HARMFUL, 0x8B5CF6, ArtsEffect.Kind.DISTURBED));
    /** Escudo mágico: aísla de la magia, del fuego y del frío. */
    public static final DeferredHolder<MobEffect, MobEffect> MAGIC_SHIELD = EFFECTS.register("magic_shield", () -> new ArtsEffect(MobEffectCategory.BENEFICIAL, 0x9FD3FF, ArtsEffect.Kind.MAGIC_SHIELD));

    // ---- Bloques conjurados: la materia hecha de maná vuelve al maná si nadie la sostiene ----
    private static BlockBehaviour.Properties conjured(MapColor c, SoundType s) {
        return BlockBehaviour.Properties.of().mapColor(c).sound(s).strength(1.2f, 3f).noLootTable().pushReaction(PushReaction.BLOCK);
    }

    public static final DeferredBlock<ConjuredBlock> CONJURED_EARTH = BLOCKS.register("conjured_earth", () -> new ConjuredBlock(conjured(MapColor.DIRT, SoundType.MUD_BRICKS)));
    public static final DeferredBlock<ConjuredBlock> CONJURED_STONE = BLOCKS.register("conjured_stone", () -> new ConjuredBlock(conjured(MapColor.STONE, SoundType.TUFF).strength(2.5f, 6f)));
    public static final DeferredBlock<ConjuredBlock> CONJURED_ICE = BLOCKS.register("conjured_ice", () -> new ConjuredBlock(conjured(MapColor.ICE, SoundType.GLASS).friction(0.98f).noOcclusion()));
    public static final DeferredBlock<ConjuredBlock> CONJURED_MAGMA = BLOCKS.register("conjured_magma", () -> new ConjuredBlock(conjured(MapColor.NETHER, SoundType.STONE).lightLevel(s -> 3).emissiveRendering((s, l, p) -> true), true));
    public static final DeferredBlock<EarthSpikeBlock> EARTH_SPIKE = BLOCKS.register("earth_spike", () -> new EarthSpikeBlock(conjured(MapColor.DIRT, SoundType.POINTED_DRIPSTONE).noOcclusion().dynamicShape()));

    // ---- Objetos ----
    public static final DeferredItem<IceBladeItem> ICE_BLADE = ITEMS.register("ice_blade", IceBladeItem::create);
    public static final DeferredItem<WordlessTreatiseItem> WORDLESS_TREATISE = ITEMS.register("wordless_treatise",
            () -> new WordlessTreatiseItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    /** Modelos para dibujar proyectiles (no aparecen en el inventario). */
    public static final DeferredItem<Item> FX_WATER = ITEMS.registerSimpleItem("fx_water_orb");
    public static final DeferredItem<Item> FX_FIRE = ITEMS.registerSimpleItem("fx_fire_orb");
    public static final DeferredItem<Item> FX_ROCK = ITEMS.registerSimpleItem("fx_rock");
    public static final DeferredItem<Item> FX_CANNON = ITEMS.registerSimpleItem("fx_stone_cannon");
    public static final DeferredItem<Item> FX_SAND = ITEMS.registerSimpleItem("fx_sand_orb");
    public static final DeferredItem<Item> FX_LIGHT = ITEMS.registerSimpleItem("fx_light_orb");
    public static final DeferredItem<Item> FX_ICICLE = ITEMS.registerSimpleItem("fx_icicle");
    public static final DeferredItem<Item> FX_LAMP = ITEMS.registerSimpleItem("fx_lamp_spirit");

    // ---- Entidades ----
    public static final DeferredHolder<EntityType<?>, EntityType<ElementBolt>> ELEMENT_BOLT = ENTITIES.register("element_bolt",
            () -> EntityType.Builder.<ElementBolt>of(ElementBolt::new, MobCategory.MISC).sized(0.5f, 0.5f).clientTrackingRange(64).updateInterval(1).build("element_bolt"));
    public static final DeferredHolder<EntityType<?>, EntityType<ArtsField>> FIELD = ENTITIES.register("field",
            () -> EntityType.Builder.<ArtsField>of(ArtsField::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(96).updateInterval(5).fireImmune().build("field"));
    public static final DeferredHolder<EntityType<?>, EntityType<LampSpirit>> LAMP_SPIRIT = ENTITIES.register("lamp_spirit",
            () -> EntityType.Builder.<LampSpirit>of(LampSpirit::new, MobCategory.MISC).sized(0.3f, 0.3f).clientTrackingRange(48).updateInterval(1).fireImmune().build("lamp_spirit"));

    public static void register(IEventBus bus) {
        ATTRIBUTES.register(bus);
        SCHOOLS.register(bus);
        Spells.registerAll(SPELLS);
        SPELLS.register(bus);
        ENTITIES.register(bus);
        EFFECTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(ArtsRegistries::attributes);
    }

    private static void attributes(EntityAttributeModificationEvent e) {
        e.getTypes().forEach(type -> ATTRIBUTES.getEntries().forEach(a -> {
            if (!e.has(type, a)) e.add(type, a);
        }));
    }
}
