# 0030. Diseño: Rice en modo oscuro y Diorama en modo claro

Fecha: 2026-12-18. Estado: Propuesta.

El propietario eligió los dos modos el 2026-12-18. El resto queda propuesto hasta que lo pruebe en su móvil.
Cambia los puntos 1 (los tonos, no su significado), 3 (la forma de los botones) y 9 de la decisión 0024; lo demás de
aquella sigue igual.

## Contexto

El propietario pidió que la app siga su guía personal de diseño, que tiene dos modos: Rice, oscuro y con la paleta
Catppuccin, y Diorama, claro, cálido y pastel. Es un lavado de cara: no cambian las funciones, los textos ni el orden
de las pantallas.

La guía está pensada para webs y programas de escritorio. Al aplicarla a una app de emergencia, tres puntos chocan con
decisiones ya tomadas:

- el fondo de Catppuccin es un gris azulado, y la app usa negro puro para gastar menos en pantallas OLED (principio 7);
- pide dos pesos de letra, 400 y 600, y la letra Atkinson Hyperlegible de la decisión 0024 tiene 400 y 700;
- describe animaciones de 150 a 250 ms, y la decisión 0024 no añade ninguna.

## Alternativas consideradas

1. **Un solo modo para todos**, Rice o Diorama. Más sencillo, pero el claro se lee mejor al sol y el oscuro gasta menos
   de noche.
2. **Catppuccin completo, con sus dos paletas** (Mocha y Latte). Latte es fría y azulada: no es el claro cálido que
   describe Diorama.
3. **Rice en modo oscuro y Diorama en modo claro, según el modo del móvil (elegida).**

## Decisión

1. **Modo oscuro, Rice:** los colores de Catppuccin Mocha sobre **negro puro**. Las tarjetas son el fondo de Catppuccin
   y se separan con un borde de 1 dp, sin sombras.
2. **Modo claro, Diorama:** papel cálido, tarjetas más claras que el papel con el mismo borde, tinta marrón y bloques en
   tonos pastel. La paleta es propia.
3. **Los colores conservan su significado** (decisión 0024): azul para moverse, ámbar para avisar y rojo solo para el
   112 y lo urgente.
4. **Todos los colores salen del tema**, en `core:ui`. También los de los marcadores del mapa y los de los apodos del
   chat. Un test falla si una pantalla escribe un color suelto, y otro comprueba que cada texto tiene un contraste de
   al menos 4,5 con su fondo (AA) y cada borde que se toca, de 3.
5. **Dos radios:** 8 dp para lo pequeño (campos y filtros) y 12 dp para tarjetas, avisos y botones. Los botones dejan de
   ser pastillas. Lo que lleva a otra pantalla se distingue porque es una fila con borde, con el texto a la izquierda y
   una flecha; lo que hace algo, porque es un botón con el texto centrado.
6. **Tres botones para toda la app:** el principal, relleno; el secundario, con borde, y el discreto, solo texto. Todos
   miden al menos 48 dp de alto, más que los 44 de la guía, que es lo que pide Android.
7. **El contenido va en una columna centrada de 600 dp como mucho.** En un móvil de pie no cambia nada; tumbado o en una
   tableta, las líneas no se alargan hasta costar de leer. El mapa sigue ocupando todo el ancho.
8. **El mapa usa las mismas paletas**, y sus nombres se leen mejor: en el estilo oscuro de Protomaps, los de las calles
   tenían un contraste de 2.
9. **Se quedan como estaban** la letra y sus dos pesos, 400 y 700; los iconos de línea, de un solo juego (Material
   Symbols), y la ausencia de animaciones.

## Consecuencias

- Añadir una pantalla es usar los componentes de `core:ui`: no hay que decidir colores, radios ni tamaños.
- Un cambio de color se hace en un solo archivo, y los tests dicen si deja de leerse.
- Las capturas del README hay que repetirlas.
- Los estilos del mapa dependen de los nombres de los colores de Protomaps: al actualizar su versión hay que generarlos
  y mirarlos.
