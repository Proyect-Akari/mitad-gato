# Mitad Gato (Fabric 1.21.11)

## Controles (se cambian en Opciones > Controles)
- **H**: transformarte / volver a humano (orejas, cola, visión nocturna)
- **R**: cuatro patas / dos patas (+25 % velocidad, salto ~1,6 bloques)
- **F5** para verte.

## Compilar
1. Instalá el JDK 25 (por ejemplo Adoptium Temurin 25).
2. Descomprimí la carpeta y abrí una terminal adentro.
3. Windows: `.\gradlew.bat build` — Linux/Mac: `chmod +x gradlew && ./gradlew build`
   (la primera vez descarga bastante y tarda varios minutos).
4. El mod queda en `build/libs/mitad-gato-1.0.0.jar` (no el `-sources`).

## Instalar
Poné ese `.jar` y Fabric API (para 1.21.11) en la carpeta `mods` de una instalación con Fabric Loader.
En multijugador tiene que estar en el servidor y en cada cliente.

## Personalizar
- Buffos: constantes al principio de `MitadGato.java`.
- Color: `src/main/resources/assets/mitadgato/textures/entity/gato.png`.
- Pose: `HumanoidModelMixin.java`. Orejas y cola: `GatoLayer.java`.
