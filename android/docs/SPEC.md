# Vampire Familiar 2 — Especificación

App nativa Android (Kotlin + Jetpack Compose) para jugar **Vampiro: La Mascarada, 3ra edición (Revised)**.
De la app web anterior solo se reutiliza el proyecto **Supabase** (auth, buckets `avatars`/`items`, y los datos que sirvan vía migración).

## 1. Productos

| Módulo | Dispositivo | Rol |
|---|---|---|
| `master` | Tablet (landscape) | Narrador: crea/edita cualquier vampiro, ítems, enemigos, mapas, controla combate y turnos. |
| `companion` | Celular (portrait) | Jugador: crea/ve su ficha, ve el mapa publicado, usa su ficha en el mapa (radial). |
| `core` | — | Modelos, motor de reglas, datos de disciplinas/armas, repositorio Supabase, tema y componentes compartidos (ficha radial, tokens, dados). |

**Sesión de juego**: el master crea una *Crónica* y abre una *Sesión* con un código de 6 letras. Los jugadores se unen con el código y eligen su vampiro. Todo se sincroniza en tiempo real (Supabase Realtime).

## 2. Reglas (Revised) que implementa el motor

### 2.1 Generación
| Gen | Rasgo máx. | Reserva de sangre | Sangre/turno |
|---|---|---|---|
| 4 | 9 | 50 | 10 |
| 5 | 8 | 40 | 8 |
| 6 | 7 | 30 | 6 |
| 7 | 6 | 20 | 4 |
| 8 | 5 | 15 | 3 |
| 9 | 5 | 14 | 2 |
| 10 | 5 | 13 | 1 |
| 11 | 5 | 12 | 1 |
| 12 | 5 | 11 | 1 |
| 13 | 5 | 10 | 1 |
| 14–15 | 5 | 10 | 1 |

Generación inicial = 13 − puntos del Trasfondo *Generación*.

### 2.2 Creación de personaje (sin bugs de puntos)
El estado de creación **nunca guarda contadores de "puntos restantes"**: se **deriva** siempre de la ficha (`dots − base` por categoría). Así deshacer, cambiar prioridades, reset o editar en cualquier orden no puede desincronizar nada.

- Atributos: prioridades 7/5/3 (cada atributo arranca en 1; máx. 5).
- Habilidades: 13/9/5 (máx. 3 sin gratuitos).
- Disciplinas: 3 (solo de clan; Caitiff cualquiera).
- Trasfondos: 5. Virtudes: 7 (cada una arranca en 1).
- Humanidad = Conciencia + Autocontrol. Fuerza de Voluntad = Coraje.
- Gratuitos: 15 (+ hasta 7 por Defectos). Costos: Atributo 5, Habilidad 2, Disciplina 7, Trasfondo 1, Virtud 2, Humanidad 1, FV 1.
- Lo que excede la prioridad se paga automáticamente con gratuitos; si no alcanzan, el punto no se puede poner (la UI lo bloquea y lo explica).
- Fases: Concepto → Atributos → Habilidades → Ventajas → Gratuitos → Toques finales. Después de "Finalizar" solo se sube con **experiencia**.

Experiencia: Atributo actual×4, Habilidad actual×2 (nueva 3), Disciplina de clan actual×5 (otra ×7, Caitiff ×6, nueva 10), Virtud actual×2, Humanidad actual×2, FV actual×1.

### 2.3 Salud
Niveles: Magullado (0), Lastimado (−1), Lesionado (−1), Herido (−2), Malherido (−2), Tullido (−5), Incapacitado.
Movimiento según herida: Lesionado/Herido → no puede correr; Malherido → máx. 3 m/turno; Tullido → arrastrarse 1 m/turno.
Tipos: contundente (/), letal (X), agravado (✱). Vampiros absorben contundente y letal con Resistencia (+Fortaleza) y **dividen a la mitad el contundente** tras absorber. Agravado (fuego, sol, garras/colmillos) solo se absorbe con Fortaleza.
Bajo Incapacitado por daño letal/contundente → letargo; por agravado → Muerte Definitiva.

### 2.4 Sangre
- Límite de gasto por turno según generación (tabla).
- **Curar**: 1 punto = 1 nivel contundente o letal. Agravado: 5 sangre + 1 FV por nivel, solo en descanso (el master lo habilita).
  En combate: máx. 1 nivel por turno y **todas las demás acciones del vampiro quedan bloqueadas** hasta su próximo turno (el master puede desbloquear).
- **Aumentar**: +1 a un Atributo Físico (Fuerza, Destreza, Resistencia) por punto, dura la escena, tope = máximo generacional. Habilidades y Atributos sociales/mentales no se pueden aumentar con sangre.
- Otros: despertar (1/noche), rubor de vida (1), costos de disciplinas.

### 2.5 Fuerza de Voluntad
1 punto por turno: 1 éxito automático en una tirada; o resistir el frenesí/Rötschreck un turno; o ignorar penalizaciones por heridas un turno; o resistir un poder mental (si la disciplina lo permite). Recupera 1 por sesión + según Naturaleza (el master lo otorga).

### 2.6 Dados
Reserva de d10, dificultad 6 por defecto. Cada 1 cancela un éxito. Sin éxitos y al menos un 1 = **fracaso total**. Especialidad: los 10 cuentan doble. Penalización por heridas resta dados. La app ofrece **tirar en la app** o **cargar el resultado** (stepper de éxitos o tocar caras de dados).

### 2.7 Movimiento por turno (medidas reales en el mapa)
- Caminar: 7 m. Trotar: 12 + Destreza m. Correr: 20 + 3×Destreza m.
- Celeridad: cada acción extra puede usarse para moverse otra vez.
- Limitado por heridas (2.3).

### 2.8 Combate
1. **Iniciativa**: Destreza + Astucia + 1d10 (la app lo tira para todos). Se declaran de menor a mayor y se resuelven de mayor a menor.
2. **Acciones múltiples**: se divide la reserva; Celeridad da acciones extra (1 sangre cada una en Revised).
3. **Ataque**:
   - Fuego: Destreza + Armas de Fuego, dificultad del arma (6 base). Quemarropa (≤2 m) −2 dif. Hasta 2× alcance: +2 dif. Apuntar: +1 dado/turno hasta Percepción. Cobertura: +1/+2 dif.
   - Cuerpo a cuerpo: Destreza + Pelea/Armas CC, dif. del arma. Mordisco: Fuerza+1 agravado, requiere presa previa.
   - Defensa: Esquivar (Destreza + Esquivar) o Bloquear/Parar; resta éxitos al ataque.
4. **Daño**: daño del arma (CC: Fuerza + X) + 1 dado por cada éxito neto después del primero. Dificultad 6.
5. **Absorción** del defensor (2.3). El daño restante se aplica automáticamente a la ficha del objetivo.
6. Extras: disparo apuntado a zona (+dif, efecto), presa/inmovilización, ráfaga/automático (armas que lo permitan), frenesí y Rötschreck (fuego/sol), chequeo de Humanidad al matar, brecha de la Mascarada.

UI de ataque: Atacar → anillo radial con armas → al elegir una se dibuja el **alcance real** (y alcance largo punteado), el resto del mapa se apaga y solo los enemigos dentro del alcance quedan tocables → modal paso a paso: tirada de ataque → (defensa del objetivo) → tirada de daño → absorción → resultado aplicado.

### 2.9 Disciplinas
Catálogo en `core` con: nombre, nivel, descripción breve (redacción propia), tirada (Atributo + Habilidad), dificultad, costo de sangre/FV, si es pasiva.
- **De escala** (Celeridad, Fortaleza, Potencia): popup con descripción, tirada si aplica y botón **Usar** si gasta sangre (se descuenta solo).
- **Con poderes por nivel** (Animalismo, Auspex, Quimerismo, Dementación, Dominación, Nigromancia, Ofuscación, Obtenebración, Presencia, Protean, Quietus, Serpentis, Taumaturgia, Vicisitud): se abre un segundo anillo radial envolviendo al primero (que queda en gris) con los poderes disponibles hasta su nivel.

## 3. Mapa
1. Master abre Google Maps en satélite, encuadra la zona y toca **Capturar**: se guarda la imagen (máx. zoom disponible) + esquinas lat/lng + metros/píxel en Supabase Storage.
2. El master puede tener varios mapas por crónica y **publicar** uno a la sesión.
3. Posiciones de fichas en metros relativos a la esquina NO del mapa (independiente de la resolución).
4. Fichas: círculo con el avatar, borde del color del clan/aliado/enemigo, mini barra de salud.
   - **Tocar** → menú radial: Sangre, FV, Salud, Disciplinas, Habilidades, Atacar, Inventario, Hoja.
   - **Mantener** → aparecen 3 aros (caminar/trotar/correr con ícono) y se puede arrastrar; al soltar se valida contra el aro máximo permitido (en combate, una vez por turno salvo acciones extra).
5. Locaciones especiales: el master pone íconos (refugio, Elíseo, peligro, objetivo, tienda, cementerio, iglesia, alcantarilla, etc.) con nombre/nota; visibles u ocultas a los jugadores.
6. Niebla/ocultos: enemigos ocultos (Ofuscación) solo visibles para el master.

## 4. Enemigos
- **Plantillas**: el master guarda enemigos (vampiros, ghouls, humanos, animales) y los suelta en el mapa.
- **Generador**: entradas: nivel de poder (Neonato, Ancilla, Anciano, Matusalén), tipo, clan, sexo, rol (matón, intrigante, erudito, explorador, guardián). Reglas:
  - Generación según poder (Neonato 12–13, Ancilla 9–11, Anciano 7–8, Matusalén 5–6).
  - Prioridad de atributos según clan + rol (p. ej. Brujah: Físicos primarios; Tremere: Mentales; Toreador/Ventrue: Sociales; Nosferatu: Físicos o Mentales, nunca Apariencia > 0).
  - Habilidades ponderadas por rol; disciplinas de clan con más puntos en la "firma" del clan.
  - Nombre aleatorio según sexo, arma acorde al rol, PV/salud/sangre coherentes.
  - El resultado se previsualiza y se puede volver a tirar o editar antes de guardarlo.

## 5. Datos (Supabase)
Ver `supabase/schema.sql`. Las fichas se guardan como `jsonb` versionado (`schema_version`) para que el modelo pueda evolucionar sin migraciones de columnas.

## 6. Hitos
1. **Base**: proyecto, motor de reglas con tests, esquema, tema gótico, login. ← *actual*
2. Creador de fichas (master + companion) y lista de vampiros.
3. Ítems/armas e inventario.
4. Captura y publicación de mapas, fichas en el mapa, arrastre con aros.
5. Menú radial completo (sangre, FV, salud, disciplinas).
6. Combate (iniciativa, ataque paso a paso, daño automático).
7. Enemigos (plantillas + generador) y locaciones.
