# Manual de Usuario — Codex Latinus

Práctica 1 · Organización de Lenguajes y Compiladores 2
Universidad de San Carlos de Guatemala · Centro Universitario de Occidente  
Luis Alejandro Regalado - 202131920
---


## 1. ¿Qué hace este programa?

Codex Latinus es un entorno para escribir, validar y traducir programas escritos en el
lenguaje **Codex Latinus** (basado en latín). El programa:

- Revisa que el código esté bien escrito y reporta los errores encontrados
- Muestra el árbol sintáctico (AST) y la tabla de símbolos del código
- Permite ver paso a paso cómo el analizador reconoce el programa
- Traduce el código a **PigLatin** y lo guarda en un archivo `.pig`

---

## 2. Requisitos e instalación

**Necesita Java 21 o superior.** Para comprobarlo:

```bash
java -version
```

**Opcional:** para ver el AST como imagen se necesita Graphviz. Sin él, el programa genera
igualmente un archivo `.dot` que se puede abrir en
[dreampuf.github.io/GraphvizOnline](https://dreampuf.github.io/GraphvizOnline).

```bash
sudo dnf install graphviz      # Fedora
sudo apt install graphviz      # Ubuntu / Debian
```

### Generar el programa

Desde la carpeta del proyecto (la que contiene `pom.xml`):

```bash
mvn clean package
```

---

## 3. Cómo abrir el programa

```bash
java -jar target/codex-latinus-1.0.0.jar
```

![Ventana al abrir el programa](SS/ventanaprograma.png)

Sin nada después del nombre del archivo, se abre la ventana. Si en cambio se le pasa un
archivo, analiza por consola sin abrir la interfaz:

```bash
java -jar target/codex-latinus-1.0.0.jar entradas/ejemplo_completo.lat
```

---

## 4. La ventana

La ventana se divide en tres zonas:

```
┌──────────────────────────────────────────────────────────┐
│ Archivo   Analizar   Ayuda                               │  Menú
├──────────────────────────────────────────────────────────┤
│ Nuevo Abrir Guardar │ Analizar │ AST  AST SVG  PigLatin  │  Barra de botones
├──────────────────────────────────────────────────────────┤
│ 1  VARIABILES>                                           │
│ 2  esto comandante : textum "Estudiante X";              │  Editor de código
│ 3                                                        │
│ 4  MAIOR>                                                │
│ 5  >> "Hola comandante!";                                │
├──────────────────────────────────────────────────────────┤
│ Errores │ Tabla de simbolos │ AST │ PigLatin │ Pila │ ... │  Pestañas de
│                                                          │  resultados
├──────────────────────────────────────────────────────────┤
│ Analisis correcto - 0 errores          Linea 5, Col 1    │  Barra de estado
└──────────────────────────────────────────────────────────┘
```

### El editor

Escriba su código aquí. El texto se colorea automáticamente mientras escribe:

| Color | Qué representa |
|---|---|
| Magenta | Marcadores de sección (`VARIABILES>`, `MUNERA>`, `MAIOR>`) |
| Azul | Palabras reservadas (`esto`, `si`, `dum`, `reddere`…) |
| Verde azulado | Tipos de dato (`numerus`, `textum`, `bool`…) |
| Celeste | Nombres de variables y funciones |
| Verde claro | Números |
| Naranja | Texto entre comillas |
| Verde | Comentarios |
| **Rojo** | Caracteres que no pertenecen al lenguaje |

![Coloreado de sintaxis](SS/erroresmarcados.png)


Si ve algo en **rojo**, ahí hay un carácter inválido.

Puede cambiar el tamaño de letra con **`Ctrl` + la rueda del ratón**.

### Los errores se marcan sobre el código

Después de analizar, los errores aparecen **subrayados con una línea ondulada** justo donde
están. Pase el mouse por encima para ver de qué se trata sin tener que buscar en la tabla.

El color indica el tipo: rojo léxico, naranja sintáctico, amarillo semántico.

![Errores subrayados en el editor](SS/erroresmarcados.png)



### La barra de estado

Abajo a la izquierda hay un punto de color con el resultado del último análisis: **verde**
si salió bien, **rojo** si hubo errores. Abajo a la derecha, la línea y columna donde está
el cursor.

---

## 5. Trabajar con archivos

Todo está en el menú **Archivo**:

![Menu Archivo desplegado](SS/menuarchivos.png)



| Opción | Atajo | Qué hace |
|---|---|---|
| Nuevo | `Ctrl+N` | Empieza un archivo en blanco con una plantilla |
| Abrir… | `Ctrl+O` | Abre un archivo `.lat` existente |
| Guardar | `Ctrl+S` | Guarda sobre el archivo actual |
| Guardar como… | | Guarda con otro nombre |
| Exportar a PigLatin (.pig) | | Guarda la traducción |
| Salir | | Cierra el programa |

El título de la ventana muestra el archivo abierto. **Si aparece un asterisco (`*`), hay
cambios sin guardar.** Al cerrar o abrir otro archivo, el programa avisa antes de perder
esos cambios.

Los archivos del lenguaje usan la extensión **`.lat`** y las traducciones **`.pig`**. Si
escribe el nombre sin extensión, el programa la agrega solo.

---

## 6. Analizar el código

Presione **F5**, o el botón **Analizar (F5)**, o el menú `Analizar > Analizar`.

### Si hay errores

Se abre la pestaña **Errores** con una tabla:

| Columna | Contenido |
|---|---|
| Tipo | Léxico, Sintáctico o Semántico |
| Línea / Columna | Dónde está el problema |
| Lexema | El texto que causó el error |
| Descripción | Qué salió mal y qué se esperaba |

Los colores distinguen el tipo: **rojo** para léxicos, **naranja** para sintácticos y
**amarillo** para semánticos.

![Pestana de errores](SS/pestaerror.png)

> **Haga doble clic sobre cualquier fila** para saltar directamente a esa línea en el editor.

Conviene corregir los errores **de arriba hacia abajo**: un error temprano suele provocar
varios más abajo que desaparecen al arreglar el primero.

### Si no hay errores

La barra de estado se pone verde y se llenan las pestañas de resultados.

---

## 7. Las pestañas de resultados

El título de cada pestaña muestra cuántos elementos tiene: `Errores (7)`,
`Pila de procesos (589)`. Así sabe si hay contenido sin abrirlas.

### Errores

La tabla descrita arriba. Vacía cuando el código está correcto.

### Tabla de símbolos

Todas las variables, arreglos, funciones y estructuras que declaró su programa:

| Columna | Contenido |
|---|---|
| Nombre | Cómo se llama |
| Categoría | Variable, Arreglo, Parámetro, Función o Structura |
| Tipo | Su tipo de dato |
| Ámbito | Dónde vive (global, dentro de una función, dentro de un ciclo…) |
| Nivel | Qué tan anidado está |
| Línea | Dónde se declaró |
| Detalle | Dimensión de arreglos, parámetros de funciones, atributos de estructuras |

![Pestana de tabla de simbolos](SS/tablasimbol.png)


### AST

El árbol sintáctico en forma de texto, con líneas que muestran cómo se anida cada
instrucción. Por ejemplo, `esto total : numerus fuerza * 2 + 1;` se ve así:

```
|-- esto total : numerus
|   '-- +
|       |-- *
|       |   |-- fuerza
|       |   '-- 2 (numerus)
|       '-- 1 (numerus)
```

![Pestana AST](SS/AST.png)

Para verlo como **imagen** hay dos opciones:

| Botón | Formato | Cuándo usarlo |
|---|---|---|
| **Ver AST** | PNG | Árboles pequeños. Se abre en una ventana dentro del programa. |
| **AST (SVG)** | SVG | Árboles grandes. Se abre en el navegador, donde puede acercar sin que se pixele y buscar texto con `Ctrl+F`. |

Ambos guardan el archivo en la carpeta `reportes/`. También están en el menú
`Analizar > Ver gráfica del AST (PNG)` y `(SVG)`.

> El PNG de un archivo mediano puede salir de más de 8000 píxeles de ancho, prácticamente
> ilegible. Para esos casos use el SVG: es vectorial, pesa menos y se genera más rápido.


### PigLatin

La traducción de su código. Se genera automáticamente al analizar, si no hubo errores.

También puede usar el botón **PigLatin** o `Analizar > Ver traducción a PigLatin`.

![Pestana PigLatin](SS/piglatin.png)



### Pila de procesos

Muestra paso a paso cómo el analizador reconoce su programa.

- A la **izquierda**, la pila: cada caja es un símbolo, y el de arriba es el tope. Las cajas
  **rosadas** son texto de su código; las **azules**, reglas de la gramática.
- A la **derecha**, el registro de operaciones realizadas hasta el paso actual.

![Pestana de pila de procesos](SS/pila.png)>

Controles:

| Botón | Qué hace |
|---|---|
| `\|<` | Va al primer paso |
| `< Atras` | Retrocede un paso |
| `Siguiente >` | Avanza un paso |
| `>\|` | Va al último paso |
| Deslizador | Salta a cualquier paso |

Las operaciones que verá:

- **shift** — se leyó un símbolo de su código y se puso en la pila
- **reduce** — varios símbolos se reconocieron como una regla y se reemplazaron por ella
- **accept** — el programa se reconoció completo

### Consola

Mensajes del programa: archivos abiertos, guardados y tiempos de análisis.

---

## 8. Traducir a PigLatin

1. Escriba o abra su código
2. Presione **F5** y corrija los errores si los hay
3. Vaya a la pestaña **PigLatin** para ver el resultado
4. Use `Archivo > Exportar a PigLatin (.pig)` para guardarlo

![Exportar a PigLatin](SS/exportpig.png)
<!-- CAPTURA PENDIENTE: el dialogo de guardar mostrando el nombre con extension .pig
     Guardar como: capturas/12-exportar-pig.png -->



> **El código debe estar libre de errores para poder traducirlo.** La traducción se genera
> recorriendo el árbol sintáctico, y ese árbol sólo se construye cuando el análisis pasa
> limpio. Si intenta traducir con errores, el programa se lo indicará.

### Cómo se ve la traducción

Los nombres y las palabras reservadas cambian; los símbolos, números y textos entre
comillas quedan igual.

**Antes:**

```
VARIABILES>
esto edad : numerus 20;

MAIOR>
>> "Hola comandante!";
edad <<
si (edad >= 18) {
    >> "Bienvenido";
} finis;

FINIS;
```

**Después:**

```
ARIABILESVay>
estoway edadway : umerusnay 20;

AIORMay>
%OINK "Hola comandante!";
edadway %OINK_OINK
isay (edadway >= 18) {
    %OINK "Bienvenido";
} inisfay;

INISFay;
```

Las reglas son:

- Si la palabra **empieza con consonantes**, se mueven al final y se agrega `ay`
  (`fuerza` → `uerzafay`)
- Si **empieza con vocal**, se agrega `way` (`inicio` → `inicioway`)
- **Imprimir** (`>>`) se convierte en `%OINK`
- **Leer** (`<<`) se convierte en `%OINK_OINK`

---

## 9. Guía rápida del lenguaje

> **El lenguaje distingue mayúsculas de minúsculas.** `FINIS` y `finis` son cosas
> distintas: `FINIS;` cierra el programa completo y `finis;` cierra un bloque.

### Estructura de un programa

Un programa tiene hasta tres secciones, **en este orden**:

```
VARIABILES>          ← Opcional: variables, arreglos y estructuras globales
    ...

MUNERA>              ← Opcional: funciones
    ...

MAIOR>               ← Obligatoria: el programa principal
    ...
FINIS;
```

### Tipos de dato

| Tipo | Guarda | Ejemplo |
|---|---|---|
| `numerus` | Números enteros | `10` |
| `decimalis` | Números con decimales | `9.81` |
| `textum` | Texto | `"Somos la resistencia"` |
| `littera` | Un solo carácter | `'a'` |
| `bool` | Verdadero o falso | `verum` / `falsus` |

### Declarar variables

```
esto mi_entero : numerus 10;
esto nombre : textum "Somos la resistencia";
esto gravedad : decimalis 9.81;
esto inicial : littera 'a';
esto activo : bool verum;
```

### Arreglos

Las posiciones empiezan en **0**.

```
series mis_enteros[2] : numerus {1, 1};    // con valores iniciales
series mis_enteros_[2] : numerus;          // sin inicializar
series nombres[2] : textum {"Hola", "Adios"};

nombres[0] = "Capitan Esparragos";
nombres[1] = nombres[0] + " clon";
```

### Estructuras

```
structura Persona {
    esto nombre: textum;
    esto edad: numerus;
} finis;

esto mi_personaje : Persona {
    nombre: "Yennifer",
    edad: 999
}
```

Al crear la variable **hay que darle valor a todos los atributos**; el orden no importa.

Se pueden anidar y usar arreglos dentro:

```
structura Selva {
    esto valido : bool;
    series animales : Animal;      // sin dimensión aquí
} finis;

esto mi_selva : Selva {
    valido: verum,
    animales: Animal[7]            // la dimensión va aquí
}

mi_selva.animales[1] = {
    nombre: "Perro",
    apodo: "Canis"
}
```

Se puede encadenar el acceso: `mi_selva.animales[1].nombre`

### Operadores

| Categoría | Símbolos |
|---|---|
| Aritméticos | `+` `-` `*` `/` |
| Relacionales | `==` `!=` `<` `>` `<=` `>=` |
| Lógicos | `&&` `\|\|` |
| Negación | `non` |
| Sumar/restar uno | `++` `--` |

### Condicionales

```
si (x > 10 && y < 5) {
    // si se cumple
} aliter (x > 10) {
    // si no se cumple la primera pero sí esta
} aliter {
    // si no se cumple ninguna
} finis;
```

La condición **debe ser booleana**. Un número no sirve como condición.

### Ciclos

```
dum (x < 100) {              // mientras
    x = x + 1;
} finis;

facere {                     // ejecuta al menos una vez
    x++;
} dum (x < 10);

per (esto i : numerus 0; i < 10; i++) {    // con iterador
    >> i;
} finis;
```

Dentro de un ciclo puede usar `perge;` (saltar a la siguiente vuelta) e `interrumpe;`
(salir del ciclo). **Sólo funcionan dentro de un ciclo.**

### Funciones

```
// Sin retorno
actio atacarCerdos(esto fuerza : numerus, esto precision : decimalis) {
    VARIABILES[
        // las variables locales van sólo aquí, al principio
    ]
    >> "atacando";
} finis;

// Con retorno
ratio numerus calcularPoder(esto fuerza : numerus) {
    VARIABILES[
        esto total : numerus fuerza * 2;
    ]
    reddere total;
} finis;

// Llamarlas
atacarCerdos(10, 0.5);
esto resultado : numerus calcularPoder(10);
```

Las variables locales **sólo se pueden declarar dentro del bloque `VARIABILES[ ]`**, nunca
dentro de un `si` o de un ciclo.

Una función `ratio` debe retornar un valor **por todos los caminos posibles**.

### Entrada y salida

```
>> "Hola comandante!";              // imprimir
>> "Bienvenido" >> comandante;      // varias cosas a la vez

comandante <<                       // leer y guardar en una variable
<<                                  // leer sin guardar
```

### Comentarios

```
// comentario de una línea

##
   comentario de
   varias líneas
##
```

---

## 10. Reglas que causan errores frecuentes

**Casi todo lleva punto y coma.** La única excepción es la lectura `<<`:

```
>> "Hola";          ✅
comandante <<       ✅  (sin punto y coma)
>> "Hola"           ❌
```

**Los atributos de una estructura se separan con `;`, no con comas:**

```
structura Persona {
    esto nombre: textum;      ✅
    esto edad: numerus;
} finis;

structura Persona {
    esto nombre: textum,      ❌
    esto apodo: textum
} finis;
```

**Al crear una variable de tipo estructura no se pone punto y coma:**

```
esto mi_personaje : Persona {
    nombre: "Yennifer",
    edad: 999
}                             ✅  termina con la llave
```

**Los booleanos llevan el tipo `bool`:**

```
esto activo : bool verum;              ✅
esto activo : verum;                   ❌
series valores[2] : bool {verum, falsus};   ✅
```

**El texto sólo se puede concatenar con `+`:**

```
>> nombre + " ok";        ✅
>> nombre * 2;            ❌
>> nombre > "otro";       ❌
```

**No se puede perder información al asignar:**

```
esto x : decimalis 10;    ✅  un entero cabe en un decimal
esto y : numerus 9.81;    ❌  un decimal no cabe en un entero
```

**Las variables se declaran sólo en `VARIABILES>` o en `VARIABILES[ ]`:**

```
si (x > 10) {
    esto y : numerus 5;   ❌  no se puede declarar dentro de un si
} finis;
```

---

## 11. Problemas comunes

**La ventana no abre y aparece texto en la terminal.**
Le pasó un archivo como argumento. Ejecute el comando sin nada después del nombre del jar.

**Al pulsar "Ver AST" dice que no encontró Graphviz.**
Instálelo con `sudo dnf install graphviz`. Mientras tanto, el archivo `reportes/ast.dot` sí
se generó y puede abrirlo en dreampuf.github.io/GraphvizOnline.

**El AST en PNG se ve gigante y no se entiende nada.**
Use el botón **AST (SVG)**. El SVG es vectorial: se abre en el navegador y puede acercarse
con `Ctrl` + rueda del ratón sin perder nitidez.

**El SVG se generó pero no se abrió el navegador.**
Algunos escritorios de Linux no soportan la apertura automática desde Java. El programa le
mostrará la ruta del archivo; ábralo manualmente con su navegador.

**Dice "Primero hay que corregir los errores del codigo" al traducir.**
La traducción necesita el árbol sintáctico, y ese árbol sólo se construye si el análisis
pasa limpio. Revise la pestaña Errores.

**La pestaña PigLatin está vacía.**
Analice primero con **F5**.

**Aparecen muchos errores de golpe.**
Corrija el primero de la lista y vuelva a analizar. Un error temprano suele arrastrar varios
más abajo.

**El programa marca error en una línea que se ve bien.**
Revise la línea **anterior**: suele faltar un punto y coma. El analizador detecta el
problema al llegar al siguiente elemento.
