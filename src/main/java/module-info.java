/**
 * This module is the core of the SpongeAPI library, containing a wide range of
 * components and APIs for developing plugins for the Sponge platform. It provides
 * support for various functionalities such as advancements, blocks, entities,
 * commands, events, world management, and more.
 * <p>
 * The module declares its dependencies, including required external libraries and
 * transitive dependencies. Additionally, it exports numerous packages that define
 * the public API for plugin developers.
 * <p>
 * <h2>Module requirements:</h2>
 * <ul>
 * <li>com.google.gson: Provides JSON parsing and serialization.</li>
 * <li>com.google.guice: Provides dependency injection.</li>
 * <li>io.leangen.geantyref: Assists with generic type reflection.</li>
 * <li>java.compiler: Supports compiling Java source files.</li>
 * <li>java.desktop: Enables use of UI-related and other AWT packages.</li>
 * <li>net.kyori.adventure: Supports rich text and components.</li>
 * <li>net.kyori.adventure.key: Manages namespaced keys.</li>
 * <li>net.kyori.adventure.text.serializer.plain: Serializes components to plain text.</li>
 * <li>org.checkerframework.checker.qual: Offers support for Checker Framework annotations.</li>
 * <li>org.spongepowered.configurate: Provides a configuration library for complex data handling.</li>
 * <li>org.spongepowered.eventimplgen.annotations (transitively): Supplies event implementation generation annotations.</li>
 * <li>org.spongepowered.math (transitively): Provides mathematical utilities for game development.</li>
 * <li>org.spongepowered.plugin.spi (transitively): Provides the plugin service provider interface.</li>
 * </ul>
 *
 * <h2>Module exports:</h2>
 * The module exports numerous packages across various categories. These packages
 * include:
 * <p>
 *     <ul>
 * <li>Core API components (e.g., `org.spongepowered.api`, `org.spongepowered.api.util`)</li>
 * <li>Advancements, commands, and events</li>
 * <li>Blocks and entities (including block entities and living entities)</li>
 * <li>Plugins, resources, and configuration management</li>
 * <li>Utilities for inventory, scoreboard, and world interaction</li>
 * <li>Services and systems such as permissions, economy, and scheduling</li>
 * <li>Networking and placeholder APIs</li>
 * <li>And many more specialized packages to support plugin development</li>
 * </ul>
 */
module org.spongepowered.api {
    requires com.google.gson;
    requires com.google.guice;
    requires io.leangen.geantyref;
    requires java.compiler;
    requires java.desktop;
    requires net.kyori.adventure;
    requires net.kyori.examination.api;
    requires net.kyori.adventure.key;
    requires net.kyori.adventure.text.serializer.plain;
    requires org.checkerframework.checker.qual;
    requires org.spongepowered.configurate;
    requires maven.artifact;
    requires transitive org.spongepowered.eventimplgen.annotations;
    requires transitive org.spongepowered.math;
    requires transitive org.spongepowered.plugin.spi;

    exports org.spongepowered.api;
    exports org.spongepowered.api.advancement;
    exports org.spongepowered.api.advancement.criteria;
    exports org.spongepowered.api.adventure;
    exports org.spongepowered.api.block;
    exports org.spongepowered.api.block.entity;
    exports org.spongepowered.api.block.transaction;
    exports org.spongepowered.api.client;
    exports org.spongepowered.api.command;
    exports org.spongepowered.api.command.exception;
    exports org.spongepowered.api.command.manager;
    exports org.spongepowered.api.command.parameter;
    exports org.spongepowered.api.command.parameter.managed.clientcompletion;
    exports org.spongepowered.api.command.parameter.managed.operator;
    exports org.spongepowered.api.command.parameter.managed.standard;
    exports org.spongepowered.api.command.registrar;
    exports org.spongepowered.api.command.registrar.tree;
    exports org.spongepowered.api.command.selector;
    exports org.spongepowered.api.config;
    exports org.spongepowered.api.data;
    exports org.spongepowered.api.data.meta;
    exports org.spongepowered.api.data.persistence;
    exports org.spongepowered.api.data.type;
    exports org.spongepowered.api.data.value;
    exports org.spongepowered.api.datapack;
    exports org.spongepowered.api.effect;
    exports org.spongepowered.api.effect.particle;
    exports org.spongepowered.api.effect.potion;
    exports org.spongepowered.api.effect.sound;
    exports org.spongepowered.api.effect.sound.music;
    exports org.spongepowered.api.entity;
    exports org.spongepowered.api.entity.attribute;
    exports org.spongepowered.api.entity.display;
    exports org.spongepowered.api.entity.explosive;
    exports org.spongepowered.api.entity.hanging;
    exports org.spongepowered.api.entity.living;
    exports org.spongepowered.api.entity.projectile;
    exports org.spongepowered.api.entity.vehicle;
    exports org.spongepowered.api.entity.weather;
    exports org.spongepowered.api.event;
    exports org.spongepowered.api.event.action;
    exports org.spongepowered.api.event.advancement;
    exports org.spongepowered.api.event.block;
    exports org.spongepowered.api.event.command;
    exports org.spongepowered.api.event.data;
    exports org.spongepowered.api.event.economy;
    exports org.spongepowered.api.event.entity;
    exports org.spongepowered.api.event.filter;
    exports org.spongepowered.api.event.filter.type;
    exports org.spongepowered.api.event.impl;
    exports org.spongepowered.api.event.lifecycle;
    exports org.spongepowered.api.event.message;
    exports org.spongepowered.api.event.network;
    exports org.spongepowered.api.event.permission;
    exports org.spongepowered.api.event.server;
    exports org.spongepowered.api.event.sound;
    exports org.spongepowered.api.event.user;
    exports org.spongepowered.api.event.world;
    exports org.spongepowered.api.fluid;
    exports org.spongepowered.api.item;
    exports org.spongepowered.api.item.enchantment;
    exports org.spongepowered.api.item.inventory;
    exports org.spongepowered.api.item.merchant;
    exports org.spongepowered.api.item.potion;
    exports org.spongepowered.api.item.recipe;
    exports org.spongepowered.api.map;
    exports org.spongepowered.api.map.color;
    exports org.spongepowered.api.map.decoration;
    exports org.spongepowered.api.network;
    exports org.spongepowered.api.network.channel;
    exports org.spongepowered.api.network.status;
    exports org.spongepowered.api.placeholder;
    exports org.spongepowered.api.plugin;
    exports org.spongepowered.api.profile;
    exports org.spongepowered.api.profile.property;
    exports org.spongepowered.api.projectile.source;
    exports org.spongepowered.api.raid;
    exports org.spongepowered.api.registry;
    exports org.spongepowered.api.resource;
    exports org.spongepowered.api.resource.pack;
    exports org.spongepowered.api.scheduler;
    exports org.spongepowered.api.scoreboard;
    exports org.spongepowered.api.scoreboard.criteria;
    exports org.spongepowered.api.scoreboard.displayslot;
    exports org.spongepowered.api.scoreboard.objective;
    exports org.spongepowered.api.service;
    exports org.spongepowered.api.service.ban;
    exports org.spongepowered.api.service.context;
    exports org.spongepowered.api.service.economy;
    exports org.spongepowered.api.service.pagination;
    exports org.spongepowered.api.service.permission;
    exports org.spongepowered.api.service.rcon;
    exports org.spongepowered.api.service.whitelist;
    exports org.spongepowered.api.spawner;
    exports org.spongepowered.api.state;
    exports org.spongepowered.api.statistic;
    exports org.spongepowered.api.tag;
    exports org.spongepowered.api.user;
    exports org.spongepowered.api.util;
    exports org.spongepowered.api.util.annotation;
    exports org.spongepowered.api.util.blockray;
    exports org.spongepowered.api.util.file;
    exports org.spongepowered.api.util.locale;
    exports org.spongepowered.api.util.metric;
    exports org.spongepowered.api.world;
    exports org.spongepowered.api.event.filter.cause;
    exports org.spongepowered.api.event.filter.data;
}
