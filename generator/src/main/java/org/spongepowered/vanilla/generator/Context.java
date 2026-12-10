/*
 * This file is part of Sponge, licensed under the MIT License (MIT).
 *
 * Copyright (c) SpongePowered <https://www.spongepowered.org>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package org.spongepowered.vanilla.generator;

import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.printer.DefaultPrettyPrinter;
import com.github.javaparser.printer.configuration.DefaultConfigurationOption;
import com.github.javaparser.printer.configuration.DefaultPrinterConfiguration;
import com.github.javaparser.printer.lexicalpreservation.LexicalPreservingPrinter;
import com.github.javaparser.utils.SourceRoot;
import com.squareup.javapoet.AnnotationSpec;
import com.squareup.javapoet.ClassName;
import com.squareup.javapoet.JavaFile;
import com.squareup.javapoet.ParameterizedTypeName;
import com.squareup.javapoet.TypeName;
import com.squareup.javapoet.TypeSpec;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.ReloadableServerResources;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

public final class Context {

    static final String INDENT = "    ";
    static final String BASE_PACKAGE = "org.spongepowered.api";
    static final String CONTENT_PACKAGE = Context.BASE_PACKAGE + ".content";
    static final String IMPL_BASE_PACKAGE = "org.spongepowered.common";
    private static final ClassName CATALOG_FOR = ClassName.get(Context.BASE_PACKAGE + ".util.annotation", "CatalogFor");
    private static @Nullable Context current;
    private final Path outputDirectory;
    private final Path implOutputDirectory;
    private final RegistryAccess registries;
    private final ReloadableServerResources resources;
    private final String licenseHeader;
    private final DefaultPrettyPrinter printer;
    private final Map<Path, SourceRoot> sourceRoots = new HashMap<>();
    private final SourceRoot implSourceRoot;
    // SpongeAPI is split into core (org.spongepowered.api) and content (org.spongepowered.api.content): this Minecraft
    // version's module (generated catalogs, then hand-written code) and the content all versions share. A class is
    // looked up there first, then in core; a new catalog goes to this version's catalogs.
    private final Path versionCatalogs;
    private final List<Path> versionRoots;
    private final List<Path> contentRoots;

    Context(final Path outputDirectory, final Path implOutputDirectory, final RegistryAccess registries, final ReloadableServerResources resources, final String licenseHeader) {
        this.outputDirectory = outputDirectory;
        this.implOutputDirectory = implOutputDirectory;
        this.registries = registries;
        this.resources = resources;
        this.licenseHeader = licenseHeader;
        final var config = new DefaultPrinterConfiguration();
        config.addOption(new DefaultConfigurationOption(DefaultPrinterConfiguration.ConfigOption.PRINT_COMMENTS, true));
        this.printer = new DefaultPrettyPrinter(config);
        this.implSourceRoot = this.newSourceRoot(implOutputDirectory);
        final Path apiRoot = outputDirectory.toAbsolutePath().getParent().getParent().getParent(); // <api>/src/main/java
        final Path versionModule = apiRoot.resolve("content").resolve("minecraft-" + this.gameVersion()).resolve("src/main");
        this.versionCatalogs = versionModule.resolve("catalog");
        this.versionRoots = List.of(this.versionCatalogs, versionModule.resolve("java"));
        this.contentRoots = List.of(this.versionCatalogs, versionModule.resolve("java"), apiRoot.resolve("content/shared/src/main/java"));
        Context.current = this;
    }

    /**
     * Gets an API class by its package relative to {@code org.spongepowered.api}, wherever the core / content split
     * put it. For code that names API classes before it is handed a context.
     */
    static ClassName apiClass(final String relativePackage, final String simpleName) {
        return Objects.requireNonNull(Context.current, "No generator context yet").relativeClass(relativePackage, simpleName);
    }

    private record Location(Path root, String pkg) {}

    private static String join(final String base, final String relativePackage) {
        return relativePackage.isBlank() ? base : String.join(".", base, relativePackage);
    }

    private static Path sourceFile(final Path root, final String pkg, final String simpleName) {
        return root.resolve(pkg.replace('.', '/')).resolve(simpleName + ".java");
    }

    private Location locate(final String relativePackage, final String simpleName) {
        for (final Path root : this.contentRoots) {
            final String pkg = Context.join(Context.CONTENT_PACKAGE, relativePackage);
            if (Files.isRegularFile(Context.sourceFile(root, pkg, simpleName))) {
                return new Location(root, pkg);
            }
        }
        return new Location(this.outputDirectory, Context.join(Context.BASE_PACKAGE, relativePackage));
    }

    // where a generated class goes: where it already is, else this version's catalogs (core before the split)
    private Location locateForWrite(final String relativePackage, final String simpleName) {
        final Location found = this.locate(relativePackage, simpleName);
        if (found.root() == this.outputDirectory && !Files.isRegularFile(Context.sourceFile(found.root(), found.pkg(), simpleName))
                && Files.isDirectory(this.versionCatalogs.getParent())) {
            return new Location(this.versionCatalogs, Context.join(Context.CONTENT_PACKAGE, relativePackage));
        }
        return found;
    }

    private SourceRoot newSourceRoot(final Path root) {
        final SourceRoot sourceRoot = new SourceRoot(root);
        sourceRoot.getParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_16);
        sourceRoot.setPrinter(this.printer::print);
        return sourceRoot;
    }

    /**
     * Gets the class declaring the given {@code RegistryTypes} field: this version's {@code MinecraftRegistryTypes} or
     * content's {@code ContentRegistryTypes} for a
     * registry of content, otherwise core's {@code RegistryTypes}.
     *
     * @param registryTypeName the registry type field, in any case
     * @return the declaring class
     */
    public ClassName registryTypes(final String registryTypeName) {
        final var field = Pattern.compile("\\b" + registryTypeName.toUpperCase(Locale.ROOT) + "\\s*=");
        // this version's registry types (not every supported version has them), then the shared content's
        for (final String holder : List.of("MinecraftRegistryTypes", "ContentRegistryTypes")) {
            final Location content = this.locate("registry", holder);
            final Path file = Context.sourceFile(content.root(), content.pkg(), holder);
            try {
                if (Files.isRegularFile(file) && field.matcher(Files.readString(file, StandardCharsets.UTF_8)).find()) {
                    return ClassName.get(content.pkg(), holder);
                }
            } catch (final IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
        return Types.REGISTRY_TYPES;
    }

    /**
     * Gets the {@code @CatalogFor} annotation a generated catalog needs: one in this version's content module that
     * lists values of a type core or shared content declares (which can't name the catalog with {@code @CatalogedBy}).
     *
     * @param relativePackage package of the catalog relative to {@code org.spongepowered.api}
     * @param simpleName the catalog's simple name
     * @param valueType the type of the catalog's values
     * @return the annotation, if the catalog needs one
     */
    public Optional<AnnotationSpec> catalogFor(final String relativePackage, final String simpleName, final TypeName valueType) {
        final ClassName value = valueType instanceof ParameterizedTypeName p ? p.rawType : (ClassName) valueType;
        final Path catalogRoot = this.locateForWrite(relativePackage, simpleName).root();
        final boolean valueInVersion = this.versionRoots.stream()
            .anyMatch(root -> Files.isRegularFile(Context.sourceFile(root, value.packageName(), value.topLevelClassName().simpleName())));
        if (!this.versionRoots.contains(catalogRoot) || valueInVersion) {
            return Optional.empty();
        }
        return Optional.of(AnnotationSpec.builder(Context.CATALOG_FOR).addMember("value", "$T.class", value).build());
    }

    public String gameVersion() {
        return SharedConstants.getCurrentVersion().name();
    }

    public RegistryAccess registries() {
        return this.registries;
    }

    public ReloadableServerResources resources() {
        return this.resources;
    }

    public ClassName relativeClass(final String relativePackage, final String simpleName, final String... simpleNames) {
        return ClassName.get(this.locate(relativePackage, simpleName).pkg(), simpleName, simpleNames);
    }

    public CompilationUnit compilationUnit(final String relativePackage, final String simpleName) {
        final Location location = this.locate(relativePackage, simpleName);
        try {
            final CompilationUnit unit = this.sourceRoots.computeIfAbsent(location.root(), this::newSourceRoot)
                .parse(location.pkg(), simpleName + ".java");
            LexicalPreservingPrinter.setup(unit);
            return unit;
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse " + simpleName + ".java", e);
        }
    }

    public CompilationUnit implCompilationUnit(final String relativePackage, final String simpleName) {
        final String pkg = relativePackage.isBlank() ? Context.IMPL_BASE_PACKAGE : String.join(".", Context.IMPL_BASE_PACKAGE, relativePackage);
        try {
            final CompilationUnit unit = this.implSourceRoot.parse(pkg, simpleName + ".java");
            LexicalPreservingPrinter.setup(unit);
            return unit;
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse " + simpleName + ".java", e);
        }
    }

  /**
   * Write the provided type to a file in the defined base package.
   *
   * @param spec type to write out to file
   * @throws IOException if thrown by javapoet
   */
  public void write(final TypeSpec spec) throws IOException {
      this.write("", spec);
  }

    /**
     * Write the provided type to a file in the defined base package.
     *
     * @param relativePackage package relative to the declared base output package
     * @param spec type to write out to file
     * @throws IOException if thrown by javapoet
     */
    public void write(final String relativePackage, final TypeSpec spec) throws IOException {
        // First write the file
        final Location location = this.locateForWrite(relativePackage, spec.name);
        final var file = JavaFile.builder(location.pkg(), spec)
            .skipJavaLangImports(true)
            .indent(Context.INDENT)
            .build();

        final Path destination = Context.sourceFile(location.root(), location.pkg(), file.typeSpec.name);
        Files.createDirectories(destination.getParent());

        try (final var writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
            // write license header
            writer.write("/*");
            writer.write(this.licenseHeader);
            writer.write("*/");
            // then file
            file.writeTo(writer);
        }
    }

    /**
     * Save out all source files modified during this operation.
     */
    void complete() {
        this.sourceRoots.values().forEach(root -> root.saveAll(StandardCharsets.UTF_8));
        this.implSourceRoot.saveAll(StandardCharsets.UTF_8);
    }
}
