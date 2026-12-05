# Data only: the Minecraft artifacts the Gradle plugins prepare, so CI can skip preparing them. Never run.
# One layer per toolchain, so an unchanged toolchain's layer is reused between tags.
FROM scratch
COPY gradle-home/caches/VanillaGradle/ /gradle-home/caches/VanillaGradle/
COPY gradle-home/caches/neoformruntime/ /gradle-home/caches/neoformruntime/
COPY gradle-home/caches/minecraftforge/ /gradle-home/caches/minecraftforge/
COPY gradle-home/caches/forge_gradle/ /gradle-home/caches/forge_gradle/
