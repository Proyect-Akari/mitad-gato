package com.tercerimpacto.enemigo;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredItem;

import com.tercerimpacto.Contenido;
import com.tercerimpacto.TercerImpacto;

/** Registro de enemigos, sus objetos y atributos. */
public final class Enemigos {
    public static final List<Supplier<? extends EntityType<?>>> TODOS = new ArrayList<>();

    public static final Supplier<EntityType<Falla>> ERRANTE = tipo("errante", Falla::new, 0.6F, 1.95F);
    public static final Supplier<EntityType<Falla>> RASTRERO = tipo("rastrero", Falla::new, 0.95F, 0.7F);
    public static final Supplier<EntityType<Serafin>> SERAFIN = tipo("serafin", Serafin::new, 1.1F, 0.8F);
    public static final Supplier<EntityType<Prisma>> OCTAEDRO = tipo("octaedro", Prisma::new, 2.4F, 2.4F);
    public static final Supplier<EntityType<Orbe>> ORBE = tipo("orbe", Orbe::new, 2.8F, 2.8F);
    public static final Supplier<EntityType<Zancudo>> ZANCUDO = tipo("zancudo", Zancudo::new, 1.4F, 3.8F);
    public static final Supplier<EntityType<Latigo>> LATIGO = tipo("latigo", Latigo::new, 1.2F, 2.4F);
    public static final Supplier<EntityType<Dron>> DRON = tipo("dron", Dron::new, 0.8F, 0.5F);
    public static final Supplier<EntityType<Jefe>> NEFILIM = jefe("nefilim", 1.1F, 4.9F);
    public static final Supplier<EntityType<Jefe>> BEHEMOT = jefe("behemot", 2.6F, 2.8F);
    public static final Supplier<EntityType<Jefe>> OFANIM = jefe("ofanim", 2.6F, 2.6F);

    public static final DeferredItem<Item> FRAGMENTO = Contenido.ITEMS.registerSimpleItem("fragmento_de_nucleo");
    public static final DeferredItem<Item> NUCLEO = Contenido.ITEMS.registerSimpleItem("nucleo_de_angel");
    public static final DeferredItem<Item> BATERIA_CARGADA = Contenido.ITEMS.registerSimpleItem("bateria_cargada");
    public static final DeferredItem<Item> CUCHILLO = Contenido.ITEMS.registerItem("cuchillo_progresivo",
            p -> new com.tercerimpacto.equipo.CuchilloItem(p, 60),
            () -> new Item.Properties().sword(ToolMaterial.IRON, 2.0F, -2.0F));

    private static <T extends Enemigo> Supplier<EntityType<T>> tipo(String id, EntityType.EntityFactory<T> fabrica,
            float ancho, float alto) {
        Supplier<EntityType<T>> t = Contenido.ENTIDADES.register(id, () -> EntityType.Builder.of(fabrica, MobCategory.MONSTER)
                .sized(ancho, alto).clientTrackingRange(10)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id(id))));
        TODOS.add(t);
        Contenido.ITEMS.registerItem("invocar_" + id, p -> new InvocarItem(p, t));
        return t;
    }

    /** Los jefes van aparte de TODOS: tienen su propio dibujo y su sello se gasta. */
    private static Supplier<EntityType<Jefe>> jefe(String id, float ancho, float alto) {
        Supplier<EntityType<Jefe>> t = Contenido.ENTIDADES.register(id, () -> EntityType.Builder.of(Jefe::new, MobCategory.MONSTER)
                .sized(ancho, alto).clientTrackingRange(20).updateInterval(1)
                .build(ResourceKey.create(Registries.ENTITY_TYPE, TercerImpacto.id(id))));
        Contenido.ITEMS.registerItem("invocar_" + id, p -> new SelloItem(p, t));
        return t;
    }

    public static void atributos(EntityAttributeCreationEvent e) {
        e.put(ERRANTE.get(), Enemigo.base(18, 0.25, 4).build());
        e.put(RASTRERO.get(), Enemigo.base(12, 0.32, 3).build());
        e.put(SERAFIN.get(), Enemigo.base(10, 0.3, 4).build());
        e.put(OCTAEDRO.get(), Enemigo.base(90, 0.2, 6).build());
        e.put(ORBE.get(), Enemigo.base(80, 0.2, 6).build());
        e.put(ZANCUDO.get(), Zancudo.atributos().build());
        e.put(LATIGO.get(), Enemigo.base(70, 0.3, 9).build());
        e.put(NEFILIM.get(), Jefe.atributos(900, 11).build());
        e.put(BEHEMOT.get(), Jefe.atributos(1000, 12).build());
        e.put(OFANIM.get(), Jefe.atributos(700, 11).build());
        e.put(DRON.get(), Enemigo.base(8, 0.3, 1).build());
    }

    public static void cargar() { }

    private Enemigos() { }
}
