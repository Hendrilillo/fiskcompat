# FiskCompat

Mod para **Minecraft 1.21.1 (NeoForge)** que carga **heropacks de Fisk's Superheroes** (hechos para la 1.7.10) sin modificarlos.

> Proyecto no oficial y sin relación con FiskFille ni con los autores de los heropacks. No incluye ningún heropack ni código de Fisk's Superheroes.

## Instalación

1. Instala NeoForge para 1.21.1 y pon `fiskcompat-x.y.z.jar` en la carpeta `mods`.
2. Arranca el juego. La primera vez, el mod **descarga solo el pack base de Fisk** (el jar original de Fisk's Superheroes, unos 14 MB) desde su página oficial de Modrinth y lo guarda en `.minecraft/heropacks`. Hace falta conexión a internet esa primera vez; si no la hay, se puede descargar después con el botón que aparece en la pantalla **Heropacks**, o poniendo el jar a mano en esa carpeta.
3. Pon los heropacks que quieras (por ejemplo `sind2.2.0.zip`) en **`.minecraft/heropacks`** (¡no en `mods`!), o instálalos desde la pantalla **Heropacks** del juego.
4. Los trajes salen en la pestaña creativa **"FiskCompat - Heropacks"**.

## Controles

- **Volar**: doble salto en el aire. Adelante vuela hacia donde miras, correr = turbo, salto/agacharse = subir/bajar. Al tocar el suelo aterrizas.
- **Habilidades 1-5**: C, V, B, N, G (se pueden cambiar en Controles). Arriba a la izquierda sale qué hace cada una con el traje puesto.
- **Máscara**: M.
- **Apuntar / repulsor**: mantén la tecla de apuntar (normalmente C) y haz clic derecho para disparar.
- **Unibeam**: pulsa y mantén su tecla (normalmente V) para cargar; dispara solo al completarse la carga.
- **Equipo del traje** (Alt izquierdo): con un objeto válido en la mano lo guarda en el traje (p. ej. TNT, pólvora o cargas de fuego para los cohetes del brazo de Sind); con la mano vacía saca el último.
- **Cohetes del brazo y similares** (`lightning_cast`): clic derecho sin apuntar y con la mano vacía cuando el traje lo permite.
- **Rayos y láseres** (energy_projection, heat_vision): mientras mantienes su tecla. Algunos trajes los usan con el clic izquierdo (entonces el clic no golpea).
- **HUD del casco** (Sind): con el casco puesto, la mano vacía y la máscara cerrada, en primera persona. JARVIS/FRIDAY se enciende y se apaga agachándote y pulsando la habilidad 5 (G).
- **Modo centinela** (en Sind, la habilidad 3 / B de los trajes que lo tienen): el traje se abre y te deja fuera; se queda como un centinela que te sigue y ataca a quien te ataque. Clic derecho sobre él: abrir/cerrar. Agachado + clic derecho: volar/aterrizar. Para volver a ponértelo, ábrelo y métete dentro.

## Sonidos

Como en Fisk, los sonidos no van dentro del heropack: el heropack dice de dónde descargarlos (`"sounds"` en su `heropack.json`). La primera vez que arranca el juego con un heropack nuevo, el mod los descarga de GitHub y los guarda en `.minecraft/fiskcompat/sounds` (los del Sind ocupan unos 6 MB y los de Fisk unos 25 MB). Las siguientes veces ya no hace falta internet. Si estás sin conexión, puedes poner el zip a mano en esa carpeta con el nombre `<dominio>-<versión>.zip` (por ejemplo `sind-18.zip`).

## Estado

| Parte | Estado |
|---|---|
| Cargar heropacks (zip, jar, carpeta) | ✅ |
| Scripts de héroes (`data/heroes/*.js`) | ✅ 149/149 del Sind + Fisk cargan |
| Scripts de renderers (`renderers/heroes/*.js`) | ✅ cargan; efectos parciales |
| Armaduras 64x64 de dos capas, luces | ✅ |
| Texturas dinámicas `.tx.json` (XOR/OR/STITCH) | ✅ |
| Casco que se abre (`opening_mask`), `overlay` | ✅ |
| Iconos de inventario | ✅ |
| Brazo en primera persona | ✅ |
| Modelos Tabula (`.tbl`, formatos nuevo y antiguo) | ✅ |
| Animaciones de modelos (`.fsk`) | ✅ mismo resultado que el intérprete de Fisk en los 254 archivos del Sind y de Fisk |
| Animaciones del cuerpo (pose de vuelo, etc.) | ✅ |
| Variables de datos sincronizadas cliente/servidor | ✅ |
| Scripts por tick (`setTickHandler`) y teclas de los scripts | ✅ |
| Teclas de habilidad (C, V, B, N, G) y máscara (M) con lista en pantalla | ✅ |
| Vuelo (doble salto), transformación, cooldown, escudo, inmunidades, atributos | ✅ |
| Apuntar, repulsores, unibeam, rayos de energía y láseres (daño y dibujo) | ✅ |
| Animaciones en primera persona (brazo al apuntar, las dos manos cuando la animación las usa) | ✅ |
| `lightning_cast` (cohetes del brazo), equipo guardado en el traje, bengalas | ✅ |
| Láseres que derriten hielo y funden bloques (si `mobGriefing` está activado) | ✅ |
| `entity.world()` para los scripts (bloques, entidades cercanas, bioma) | ✅ |
| Sonidos de los heropacks (descarga, eventos de sonido, bucles, fundidos, funciones `override`, `entity.playSound`) | ✅ |
| Modo centinela (`sentry_mode`): salir del traje, centinela que sigue y dispara, volver a entrar | ✅ |
| HUD del casco en primera persona (JARVIS/FRIDAY de Sind: brújula, altura, velocidad, coordenadas, estado del traje...) | ✅ |
| Partículas de los trajes (humo de las botas y propulsores, explosiones, burbujas...) | ✅ |
| Escudos y cuchillas de energía (efecto `fiskheroes:shield`: Mark 50, Mark 85...), bloqueo con escudo, `fiskheroes:blade` | ✅ |
| Lista de teclas al estilo de Fisk, temblor de cámara con turbo, visión nocturna de los cascos | ✅ |

## Desarrollo

- `gradle build` → `build/libs/`.
- `gradle test` carga los heropacks de `../testgame/heropacks` fuera del juego e imprime los errores y la API de Fisk que aún falta.
- `gradle runAutotest` (con `run/saves/test` creado) abre el juego, monta una escena con trajes, hace capturas en `run/screenshots` y se cierra. Se puede elegir qué trajes con `-Dsuits=sind:mark2,sind:mark3`; con `-Dmode=attacks` prueba los ataques.
- `docs/api/` tiene las firmas de la API JS de Fisk (para saber qué implementar) y `docs/sind-inventory.md` lo que usa el pack Sind.

## Instalador de heropacks (dentro del juego)

En el menú principal, el botón pequeño a la izquierda del de idioma (o **Mods → FiskCompat → Configurar**) abre la pantalla **Heropacks**:

- A la derecha están los **activados** y a la izquierda los **desactivados**. Para pasar uno de lado, pulsa la flecha de su icono (o haz doble clic). Los desactivados se guardan en `heropacks/.deselected`.
- **Arrastra** archivos `.zip` de heropacks a la ventana del juego para instalarlos.
- **Instalar con enlace**: pega un enlace de descarga directa al `.zip`. Si ya tenías ese heropack (mismo dominio), la versión antigua se desactiva.
- Un nombre en rojo indica que hay dos heropacks activados con el mismo dominio.
- Al pulsar **Hecho**, los heropacks se recargan sin reiniciar el juego.

## Heropacks con fallos

El mod intenta que los heropacks funcionen aunque tengan errores, sin tocar sus archivos:

- **Scripts que no se pueden leer** (comas o puntos y coma de más, comillas tipográficas, llaves sin cerrar...): se arreglan solos al cargarlos.
- **JSON con comas de más o que faltan**: se leen igual.
- **Trajes que fallan a medias**: se usa lo que llegó a cargar.
- **Efectos que fallan al dibujarse**: se salta ese efecto y el resto del traje se dibuja.
- **Objetos de Fisk que el mod no tiene** pero que un heropack pide: se crean solos al arrancar, con el nombre y la textura del jar de Fisk.

### Autoarreglo de funciones que el mod no tiene

Si un heropack usa funciones que este mod todavía no tiene, el traje ya no se rompe:

- Al cargar cada script, el mod busca las llamadas a funciones que no conoce y las **protege**: si la función no existe, devuelve un valor vacío y el resto del script sigue funcionando (antes se cortaba todo lo que venía detrás).
- **Aprende de los errores**: si jugando salta un error de "función que no existe" que no había previsto, lo apunta en `config/fiskcompat-autofix.json` y desde la siguiente carga de heropacks (o al reiniciar) también lo protege.
- En la pantalla **Heropacks** hay un botón **Informe** que enseña, por heropack, qué se ha arreglado solo (en verde) y qué sigue sin funcionar (en naranja). Se puede guardar en `fiskcompat-informe.txt`.

Lo que no puede hacer es inventarse una habilidad que el mod no tiene programada: el traje carga y funciona, pero esa función concreta no hace nada.

## Compatibilidad con Sable (opcional)

Con [Sable](https://modrinth.com/mod/sable) instalado, las telarañas, los tentáculos, la pistola gancho, los rayos, las balas, el escudo y los proyectiles funcionan sobre sus barcos (se pegan, los siguen y los empujan). Sin Sable el mod funciona igual.

## Nota sobre el código

El código de las versiones 0.9 a 0.18 se recuperó a partir del jar 0.18.0 (descompilado), así que ha perdido los comentarios y algunos nombres de variables. Para compilar la parte de Sable hay que poner su jar en `libs/` (no se incluye en el repositorio).

## Descargar todos los heropacks compatibles

En la pantalla de Heropacks → **Con enlace** hay un botón **Descargar todos los heropacks compatibles** (solo desde el menú principal).
Busca heropacks de Fisk 1.7.10, los descarga de su página oficial, los carga y comprueba cada traje. Solo deja activados los que
cargan sin ningún fallo (sin trajes rotos, sin funciones desconocidas y sin habilidades sin programar); los demás quedan
desactivados en la lista, por si quieres activarlos a mano.

- **Modrinth**: siempre.
- **CurseForge**: solo si pones tu propia clave en `config/fiskcompat-curseforge.txt` (el archivo se crea solo, con las
  instrucciones dentro). La clave es gratis y personal; el mod no lleva ninguna. Los heropacks cuyo autor no permite descargas
  externas se saltan.

La comprobación detecta fallos al cargar; una habilidad que solo falle al usarla no se puede detectar de antemano.

## Trajes dentro de trajes (gantry de Sind, mini trajes)

Los heropacks guardan trajes dentro de otros trajes (el *gantry* de Sind, la ropa de Tony, las piezas del Mark 42...).
Para meter una pieza: ponte el traje que la guarda, coge la pieza en la mano y pulsa la tecla de **equipo** (Alt izquierdo por
defecto). Con la mano vacía, la misma tecla saca lo último que guardaste.

Gantry: ponte las 4 piezas del gantry, guarda las 4 piezas de un traje compatible (Mark 2, 3, 4, 6 o War Machine Mk 1), ponte
sobre un cuadrado de 5x5 pistones y pulsa la tecla 1. Al terminar, el gantry queda guardado como "traje en miniatura" en el
equipo del traje nuevo; al usar un traje en miniatura (clic derecho) te lo pones.

## Tus heropacks se instalan solos

Al arrancar, FiskCompat instala los heropacks que faltan de esta lista (los que se han probado con el mod): Soul Industries,
Secret Heroes, Knights, JMCT, Advanced Heroes, Burden, CW Heropack, DFisk, Spider Addon, Spider Freaks, Spiders Heropack,
Superior (Iron Spider), The Pack With Things y The Melon Farm.

- Se bajan de CurseForge con **tu** clave (`config/fiskcompat-curseforge.txt`); el mod no lleva ninguna ni ningún heropack.
- Los que su autor no deja descargar desde otros programas se saltan; el **Informe** dice cuáles son para bajarlos a mano.
- Cada uno se instala una sola vez (queda apuntado en `config/fiskcompat-mispacks.txt`): si lo borras, no vuelve.
- Puede bajar una versión más nueva que la que se probó.

## NPCs con traje

**Villanos que salen solos:** de noche, en el mundo normal, a veces aparece cerca de un jugador un villano con un traje al
azar de tus heropacks. Usa los poderes del traje (rayos, disparos, vuelo...) y te ataca. Se ajusta en
`config/fiskcompat-npcs.txt` (activar/desactivar, cada cuánto, probabilidad, máximo a la vez, solo de noche, qué trajes y
probabilidad de soltar piezas). Respeta la regla `doMobSpawning` y la dificultad pacífica.

**NPCs que pones tú:**
- `/fiskcompat npc "sind:mark3" amigo` o `... enemigo`: aparece en tu sitio con ese traje (el nombre se autocompleta).
- `/fiskcompat villano`: un villano al azar a tu lado.
- **Huevo generador de héroe** (pestaña FiskCompat en creativo): sale un amigo sin traje. Clic derecho con una pieza de traje
  o un traje en miniatura para vestirlo; clic derecho con la mano vacía le quita el traje; agachado + clic derecho con la
  mano vacía cambia entre amigo y enemigo.

Los amigos se quedan cerca de donde los pusiste y atacan a monstruos y villanos; los enemigos atacan a jugadores (no en
creativo), aldeanos, gólems y amigos.

## Create: Aviate

Si tienes Create: Aviate, los trajes que pueden volar (o planear) no pasan frío por la altura. Solo afecta al frío de
altura de Aviate: la nieve polvo congela igual que siempre. Sin Aviate instalado no hace nada.

## Tizio's Space Project

Si tienes Tizio's Space Project, los trajes que pueden respirar en el espacio (la propiedad `BREATHE_SPACE` de los
heropacks: Iron Man con el casco cerrado, Superman...) cuentan como traje espacial completo: dan oxígeno y aíslan del
frío y el calor del espacio, igual que los trajes del propio mod. Sin ese mod instalado no hace nada.

Además, `config/fiskcompat-espacio.txt` añade más trajes. Por defecto: todos los Iron Man del Mark 4 en adelante, War
Machine (menos el Mk1) e Iron Spider de Soul Industries. Esos dan oxígeno con el casco cerrado y protegen del frío
siempre. Una línea con `frio:` delante solo protege del frío; con `-` delante excluye un traje. Se aplica al guardar.

Para usar Tizio en un mundo de Earth Platform hace falta un datapack que diga que la Tierra es `earthplatform:cubic`
(sobrescribe `data/tsp/solar_systems/solar_system.json`).
