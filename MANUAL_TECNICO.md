# Manual Técnico — Codex Latinus

Práctica 1 · Organización de Lenguajes y Compiladores 2
Universidad de San Carlos de Guatemala · Centro Universitario de Occidente
Segundo semestre 2026  
Luis Alejandro Regalado- 202131920
---

## 1. Tecnologías utilizadas

| Tecnología | Versión | Para qué se usa                                                            |
|---|---------|----------------------------------------------------------------------------|
| **Java** | 25+     | Lenguaje de implementación                                                 |
| **ANTLR4** | 4.13.2  | Generación del lexer y el parser a partir de la gramática                  |
| **Maven** | 3.9+    | Construcción del proyecto y manejo de dependencias                         |
| **Swing** | JDK     | Interfaz gráfica de escritorio                                             |
| **RSyntaxTextArea** | 3.5.4   | Componente de editor con numeración de línea y resaltado                   |
| **FlatLaf** | 3.5.4   | Look and feel oscuro. |
| **Graphviz** | externo | Renderizado del AST a PNG y SVG desde archivos DOT                         |

### Por qué estas elecciones

**ANTLR4 sobre JFlex/CUP.** Permite escribir reglas
recursivas por la izquierda directamente (`expr : expr '+' expr`), lo que hace que la
precedencia de operadores quede expresada por el orden de las alternativas en lugar de
requerir una cascada de no terminales.

**RSyntaxTextArea con un `TokenMaker` propio.**  La librería aporta el
componente de edición (numeración, selección, deshacer)

---

## 2. Arquitectura general

El compilador está organizado en fases, cada una consumiendo la salida de la anterior:

```
Código fuente (.lat)
        │
        ▼
┌───────────────────┐
│  Análisis léxico  │  CodexLatinusLexer (generado por ANTLR)
│                   │  ErroresLexicos ─────────────┐
└───────────────────┘                              │
        │ tokens                                   │
        ▼                                          │
┌───────────────────┐                              │
│ Análisis sintáct. │  CodexLatinusParser          │
│                   │  ErroresSintacticos ─────────┤
└───────────────────┘                              │
        │ parse tree (CST de ANTLR)                │
        ▼                                          ▼
┌───────────────────┐                        ┌──────────────┐
│ Construcción AST  │  ConstructorAST        │ ListaErrores │
└───────────────────┘                        └──────────────┘
        │ AST propio                               ▲
        ▼                                          │
┌───────────────────┐                              │
│ Análisis semántico│  AnalizadorSemantico ────────┘
│                   │  → TablaSimbolos
└───────────────────┘
        │
        ├──────────────┬──────────────┬────────────────┐
        ▼              ▼              ▼                ▼
   GeneradorDot   PanelTablaSim   PanelPila    TraductorPigLatin
   (AST → PNG)    (símbolos)      (shift/red)  (AST → .pig)
```

La clase `Compilador` es la fachada que orquesta todo. La interfaz gráfica nunca habla
directamente con ANTLR: llama a `Compilador.analizar(String)` y consulta los resultados.

### Por qué un AST propio y no el parse tree de ANTLR

El parse tree que produce ANTLR conserva **cada** paréntesis, punto y coma y un nivel de
anidamiento por cada grado de precedencia. Una sola línea como
`esto total : numerus fuerza * 2;` genera:

```
(declVariable esto total : (tipo numerus) (expr (expr (accesor fuerza)) * (expr 2)) ;)
```

El árbol completo del archivo de ejemplo salía en una sola línea de ~7000 caracteres:
imposible de graficar e incómodo de recorrer. El AST propio elimina ese ruido y deja un
nodo por concepto del lenguaje:

```
esto total : numerus
'-- *
    |-- fuerza
    '-- 2 (numerus)
```
Ejemplo de AST generado:
![Graphiz](SS/AST.png)

---

## 3. Diagrama de clases

### 3.1 Núcleo del AST

```mermaid
classDiagram
    class Nodo {
        <<abstract>>
        #int linea
        #int columna
        +getEtiqueta() String
        +getHijos() List~Nodo~
        +aceptar(Visitante) T
    }

    class Expresion {
        <<abstract>>
        -Tipo tipoCalculado
        +getTipoCalculado() Tipo
        +setTipoCalculado(Tipo)
    }

    class Instruccion {
        <<interface>>
    }

    class Visitante~T~ {
        <<interface>>
        +visitarPrograma(Programa) T
        +visitarAcceso(Acceso) T
        +visitarOperacionBinaria(...) T
        +... 28 métodos
    }

    class Tipo {
        -Base base
        -String nombreStructura
        -Tipo tipoElemento
        +getJerarquia() int
        +esPrimitivo() bool
        +dominante(Tipo, Tipo)$ Tipo
    }

    class Programa {
        -List~Nodo~ declaracionesGlobales
        -List~Funcion~ funciones
        -List~Instruccion~ principal
    }

    Nodo <|-- Expresion
    Nodo <|-- Programa
    Nodo ..> Visitante : aceptar()
    Expresion ..> Tipo
    Programa ..|> Nodo
```

`Nodo` expone `getEtiqueta()` y `getHijos()`, lo que permite que **el generador de la
gráfica sea una sola función recursiva** en vez de un método por tipo de nodo. El recorrido
con lógica (semántico y traductor) usa el patrón Visitante, que da verificación en tiempo
de compilación: agregar un nodo nuevo obliga al compilador a señalar todos los visitantes
que faltan actualizar.

### 3.2 Jerarquía de nodos

```mermaid
classDiagram
    class Nodo
    class Expresion
    class Instruccion { <<interface>> }

    Nodo <|-- Expresion

    Expresion <|-- Literal
    Expresion <|-- OperacionBinaria
    Expresion <|-- OperacionUnaria
    Expresion <|-- Acceso
    Expresion <|-- LiteralStructura
    Expresion <|-- ReservaArreglo
    Expresion <|-- IncrementoDecremento
    Expresion <|-- LlamadaFuncion

    Instruccion <|.. IncrementoDecremento
    Instruccion <|.. LlamadaFuncion
    Instruccion <|.. Asignacion
    Instruccion <|.. Si
    Instruccion <|.. Dum
    Instruccion <|.. Facere
    Instruccion <|.. Per
    Instruccion <|.. ControlCiclo
    Instruccion <|.. Reddere
    Instruccion <|.. Imprimir
    Instruccion <|.. Leer
    Instruccion <|.. DeclaracionVariable
    Instruccion <|.. DeclaracionArreglo
    Instruccion <|.. DeclaracionStructura

    Nodo <|-- Asignacion
    Nodo <|-- Si
    Nodo <|-- Funcion
    Nodo <|-- Parametro
    Nodo <|-- CampoStructura
```

**`Instruccion` es una interfaz y no una clase** por una razón concreta: `x++` y
`calcular(10)` son simultáneamente expresión e instrucción. Java no permite herencia
múltiple de clases, así que con `Expresion` como clase abstracta e `Instruccion` como
interfaz marcadora, `IncrementoDecremento extends Expresion implements Instruccion`
funciona sin duplicar código.

### 3.3 Tabla de símbolos

```mermaid
classDiagram
    class TablaSimbolos {
        -Ambito global
        -Ambito actual
        -Map~String,SimboloStructura~ structuras
        -List~Simbolo~ historial
        +abrirAmbito(String) Ambito
        +cerrarAmbito()
        +declarar(Simbolo) bool
        +buscar(String) Simbolo
        +declararStructura(...) bool
    }

    class Ambito {
        -String nombre
        -Ambito padre
        -int nivel
        -Map~String,Simbolo~ simbolos
        +declarar(Simbolo) bool
        +buscar(String) Simbolo
        +buscarLocal(String) Simbolo
    }

    class Simbolo {
        <<abstract>>
        #String nombre
        #Tipo tipo
        #String nombreAmbito
        #int nivelAmbito
        +getCategoria() Categoria
        +getDetalle() String
    }

    class SimboloVariable {
        -Categoria categoria
        -Integer dimension
        -bool inicializada
    }

    class SimboloFuncion {
        -List~SimboloVariable~ parametros
        +esActio() bool
    }

    class SimboloStructura {
        -Map~String,CampoStructura~ campos
        +agregarCampo(...) bool
        +getCampo(String) CampoStructura
    }

    TablaSimbolos "1" *-- "*" Ambito
    Ambito "1" o-- "*" Simbolo
    Ambito --> Ambito : padre
    Simbolo <|-- SimboloVariable
    Simbolo <|-- SimboloFuncion
    Simbolo <|-- SimboloStructura
```

Aca se tomaron dos decisiones de diseño:

- **La tabla lleva un historial.** Al cerrar un ámbito los símbolos no se pierden: se
  acumulan en una lista. Sin esto, al terminar el análisis sólo quedarían los globales y la
  gráfica de la tabla saldría casi vacía.
- **Las estructuras viven en un registro aparte del de variables.** Resolver un acceso
  encadenado como `mi_selva.animales[1].nombre` obliga a saltar de definición en
  definición; tener un registro dedicado de tipos hace ese salto directo.

### 3.4 Fases y salidas

```mermaid
classDiagram
    class Compilador {
        -ListaErrores errores
        -ParseTree arbolAntlr
        -Programa ast
        -TablaSimbolos tablaSimbolos
        -List~EstadoPila~ estadosPila
        +analizar(String) bool
        +getAst() Programa
        +getTablaSimbolos() TablaSimbolos
        +getEstadosPila() List
        +traducirAPigLatin() String
    }

    class ConstructorAST { +visit(ParseTree) Nodo }
    class AnalizadorSemantico { +getTabla() TablaSimbolos }
    class TraductorPigLatin { +traducir(Programa) String }
    class RegistradorPila { +registrar(Parser, ParseTree)$ List }
    class GeneradorDot { +generarImagen(Nodo, Path) Path }

    Compilador --> ConstructorAST
    Compilador --> AnalizadorSemantico
    Compilador --> TraductorPigLatin
    Compilador --> RegistradorPila
    AnalizadorSemantico ..|> Visitante
    TraductorPigLatin ..|> Visitante
```

---

## 4. Especificación del lenguaje

> **Todo el lenguaje es case sensitive.** `FINIS` (cierra `MAIOR>`) y `finis` (cierra
> bloques) son tokens distintos.

### 4.1 Palabras reservadas

**Marcadores de sección** — se definen como tokens atómicos para que no choquen con los
operadores `>` y `>>`:

| Token | Lexema | Significado |
|---|---|---|
| `SEC_VARIABILES` | `VARIABILES>` | Inicio de la sección de declaraciones globales |
| `SEC_MUNERA` | `MUNERA>` | Inicio de la sección de funciones |
| `SEC_MAIOR` | `MAIOR>` | Inicio del cuerpo principal |
| `VAR_BLOCK` | `VARIABILES[` | Apertura del bloque de variables locales |
| `FINIS_MAY` | `FINIS` | Fin del programa |

**Declaraciones y estructuras:**

| Token | Lexema | Significado |
|---|---|---|
| `ESTO` | `esto` | Declaración de variable |
| `SERIES` | `series` | Declaración de arreglo |
| `STRUCTURA` | `structura` | Definición de tipo del usuario |
| `FINIS` | `finis` | Cierre de bloque |

**Control de flujo:**

| Token | Lexema | Equivalente |
|---|---|---|
| `SI` | `si` | if |
| `ALITER` | `aliter` | else / else if |
| `DUM` | `dum` | while |
| `FACERE` | `facere` | do (do-while) |
| `PER` | `per` | for |
| `PERGE` | `perge` | continue |
| `INTERRUMPE` | `interrumpe` | break |

**Funciones:**

| Token | Lexema | Significado |
|---|---|---|
| `ACTIO` | `actio` | Función sin retorno |
| `RATIO` | `ratio` | Función con retorno |
| `REDDERE` | `reddere` | return |

**Tipos y literales:**

| Token | Lexema | Significado |
|---|---|---|
| `NUMERUS` | `numerus` | Entero |
| `DECIMALIS` | `decimalis` | Punto flotante |
| `TEXTUM` | `textum` | Cadena |
| `LITTERA` | `littera` | Carácter |
| `BOOL` | `bool` | Booleano |
| `VERUM` | `verum` | Literal verdadero |
| `FALSUS` | `falsus` | Literal falso |
| `NON` | `non` | Negación lógica |

### 4.2 Símbolos

| Categoría | Símbolos |
|---|---|
| Aritméticos | `+` `-` `*` `/` |
| Relacionales | `==` `!=` `<` `>` `<=` `>=` |
| Lógicos | `&&` `\|\|` |
| Incremento / decremento | `++` `--` |
| Asignación | `=` |
| Entrada / salida | `>>` (imprimir) · `<<` (leer) |
| Agrupación | `(` `)` `{` `}` `[` `]` |
| Puntuación | `;` `,` `:` `.` |

### 4.3 Expresiones regulares de los tokens

| Token | Expresión |
|---|---|
| `ENTERO` | `[0-9]+` |
| `DECIMAL` | `[0-9]+ '.' [0-9]+` |
| `CADENA` | `'"' ( ESC_SEQ \| ~["\\\r\n] )* '"'` |
| `CARACTER` | `'\'' ( ESC_SEQ \| ~['\\\r\n] ) '\''` |
| `ID` | `[a-zA-Z_] [a-zA-Z_0-9]*` |
| `ESC_SEQ` | `'\\' ["'\\nrt]` |
| `COMENTARIO_LINEA` | `'//' ~[\r\n]*` |
| `COMENTARIO_BLOQUE` | `'##' .*? '##'` |
| `WS` | `[ \t\r\n\u000C]+` |

**Los espacios y comentarios van al canal oculto de ANTLR (`channel(HIDDEN)`), no se
descartan con `skip`.** El parser los sigue ignorando porque `CommonTokenStream` sólo lee
el canal por defecto, pero el coloreador de la interfaz necesita verlos para pintar cada
línea completa sin espacios en blacno o vacios.

### 4.4 Gramática

La gramática completa está en
`src/main/antlr4/com/usac/codexlatinus/parser/CodexLatinus.g4`. Reglas principales:

```antlr
programa
    : seccionVariables? seccionMunera? seccionMaior EOF ;

seccionVariables : SEC_VARIABILES declaracionGlobal* ;
seccionMunera    : SEC_MUNERA funcion* ;
seccionMaior     : SEC_MAIOR instruccion* FINIS_MAY PYC ;

declStructura
    : STRUCTURA ID LLAVE_A campoStructura* LLAVE_C FINIS PYC ;

declVariable
    : ESTO ID DOSP (VERUM | FALSUS) PYC          # varBoolSinTipo
    | ESTO ID DOSP ID literalStructura PYC?      # varStructura
    | ESTO ID DOSP tipo expr? PYC                # varSimple ;

declArreglo
    : SERIES ID COR_A expr COR_C DOSP tipo listaValores? PYC   # arregloTipado
    | SERIES ID COR_A expr COR_C DOSP listaValores PYC         # arregloSinTipo ;

funcion
    : ACTIO ID PAR_A parametros? PAR_C
      LLAVE_A bloqueVariables? instruccion* LLAVE_C FINIS PYC   # funcionActio
    | RATIO tipo ID PAR_A parametros? PAR_C
      LLAVE_A bloqueVariables? instruccion* LLAVE_C FINIS PYC   # funcionRatio ;

accesor      : ID sufijoAcceso* ;
sufijoAcceso : PUNTO ID  # sufijoAtributo
             | COR_A expr COR_C  # sufijoIndice ;

expr
    : PAR_A expr PAR_C                              # exprAgrupacion
    | accesor (INCR | DECR)                         # exprIncDec
    | (MENOS | NON) expr                            # exprUnaria
    | expr (POR | DIV) expr                         # exprMulDiv
    | expr (MAS | MENOS) expr                       # exprSumRes
    | expr (MENORI | MAYORI | MENOR | MAYOR) expr   # exprRelacional
    | expr (IGUALDAD | DIFERENTE) expr              # exprIgualdad
    | expr AND expr                                 # exprAnd
    | expr OR expr                                  # exprOr
    | llamadaFuncion                                # exprLlamada
    | accesor                                       # exprAccesor
    | ENTERO | DECIMAL | CADENA | CARACTER | VERUM | FALSUS ;
```

**Precedencia de operadores.** En ANTLR4 las alternativas de una regla recursiva por la
izquierda se evalúan en orden: la primera tiene la precedencia más alta. El orden de arriba
produce la precedencia estándar (unarios → multiplicativos → aditivos → relacionales →
igualdad → `&&` → `||`), verificado con `fuerza * 2 + 1`, que se agrupa como
`+(*(fuerza,2), 1)`.

### 4.5 Reglas confirmadas con el auxiliar

| Tema | Regla |
|---|---|
| Punto y coma | Obligatorio en todas las instrucciones **excepto** la lectura `<<` |
| Saltos de línea | Se ignoran; lo que cierra la instrucción es el `;` |
| Campos de `structura` | Separados por `;`, nunca por `,` |
| Valores por defecto en `structura` | No permitidos al definir la estructura |
| Literal de estructura | Termina con `}` (sin `;` ni `finis`) |
| Arreglo | Sólo `series id[n] : tipo {valores};` |
| Arreglo dentro de `structura` | Sin dimensión: `series animales : Animal;` |
| Reserva de arreglo en el literal | `animales: Animal[7]`, sin lista de inicialización |
| Estructuras locales | Permitidas, sólo dentro del bloque `VARIABILES[ ]` |
| Retorno de funciones | Puede ser un tipo `structura` |
| Booleanos | El lenguaje quedó **tipado**: siempre `bool` |
| Acceso encadenado | `a.b.c`, `a[i].b`, `a.b[i].c`, sin límite de profundidad |
| `++` / `--` | Válidos en cualquier parte, no sólo en el ciclo `per` |
| Traducción a PigLatin | **Todo** se traduce: identificadores, palabras reservadas y marcadores de sección |
| Ejecución | No se ejecuta nada; el `>>` y el `<<` sólo se traducen, no se interpretan |

---

## 5. Tabla de compatibilidad de tipos

### 5.1 Jerarquía

El enunciado define esta jerarquía para la inferencia implícita:

| Tipo | Jerarquía |
|---|---|
| `textum` | 5 |
| `decimalis` | 4 |
| `numerus` | 3 |
| `littera` | 2 |
| `bool` | 1 |

Al operar dos tipos compatibles, **el resultado toma siempre la jerarquía más alta**.

### 5.2 Operadores aritméticos

**Suma (`+`)** — con `textum` se convierte en concatenación:

| `+` | numerus | decimalis | textum | littera | bool |
|---|---|---|---|---|---|
| **numerus** | numerus | decimalis | textum | numerus | numerus |
| **decimalis** | decimalis | decimalis | textum | decimalis | decimalis |
| **textum** | textum | textum | textum | textum | textum |
| **littera** | numerus | decimalis | textum | littera | littera |
| **bool** | numerus | decimalis | textum | littera | bool |

**Resta, multiplicación y división (`-` `*` `/`)** — `textum` no participa:

| `-` `*` `/` | numerus | decimalis | textum | littera | bool |
|---|---|---|---|---|---|
| **numerus** | numerus | decimalis | ❌ | numerus | numerus |
| **decimalis** | decimalis | decimalis | ❌ | decimalis | decimalis |
| **textum** | ❌ | ❌ | ❌ | ❌ | ❌ |
| **littera** | numerus | decimalis | ❌ | littera | littera |
| **bool** | numerus | decimalis | ❌ | littera | bool |

### 5.3 Operadores relacionales

`==` `!=` `<` `>` `<=` `>=` producen siempre `bool`. El `textum` no participa en ninguna
comparación, porque el enunciado especifica que *"sólo se puede concatenar con los otros
(con una suma)"*.

| Relacional | numerus | decimalis | textum | littera | bool |
|---|---|---|---|---|---|
| **numerus** | bool | bool | ❌ | bool | bool |
| **decimalis** | bool | bool | ❌ | bool | bool |
| **textum** | ❌ | ❌ | ❌ | ❌ | ❌ |
| **littera** | bool | bool | ❌ | bool | bool |
| **bool** | bool | bool | ❌ | bool | bool |

> Esta interpretación es estricta. Si se decidiera permitir comparar dos `textum` con `==`,
> basta con poner `PERMITIR_COMPARAR_TEXTUM = true` en `AnalizadorSemantico`: está aislado
> en una sola constante justo por eso.

### 5.4 Operadores lógicos y negación

`&&`, `||` y `non` exigen operandos `bool` y producen `bool`. Cualquier otro tipo es error.

### 5.5 Compatibilidad en asignaciones

Regla aplicada:

- **`littera` → `numerus` → `decimalis`** se puede ampliar (asignar un tipo de menor
  jerarquía a uno mayor). El enunciado lo usa: `esto mi_float : decimalis 12.4;
  mi_float = 17 / 2;` asigna un `numerus` a un `decimalis`.
- **Estrechar es error** (`decimalis` a `numerus`), porque se perdería información.
- **`bool` y `textum` exigen coincidencia exacta.** Meter un número en un `bool` no tiene
  sentido, y admitir cualquier cosa en un `textum` por su jerarquía alta sería confuso.
- **Arreglos y estructuras** exigen coincidencia exacta de tipo.

| Destino ↓ / Valor → | numerus | decimalis | textum | littera | bool |
|---|---|---|---|---|---|
| **numerus** | ✅ | ❌ | ❌ | ✅ | ❌ |
| **decimalis** | ✅ | ✅ | ❌ | ✅ | ❌ |
| **textum** | ❌ | ❌ | ✅ | ❌ | ❌ |
| **littera** | ❌ | ❌ | ❌ | ✅ | ❌ |
| **bool** | ❌ | ❌ | ❌ | ❌ | ✅ |

---

## 6. Coloreado de código

El ingeniero indicó que el coloreado debe generarse desde el análisis léxico propio, y que
los plugins sólo pueden usarse para el ingreso del texto. Por eso `ColoreadorCodex` **no
usa las palabras predefinidas de RSyntaxTextArea**: su método `getWordsToHighlight()`
devuelve un mapa vacío a propósito.

Funcionamiento:

1. RSyntaxTextArea pide los tokens **línea por línea**.
2. Se ejecuta `CodexLatinusLexer` sobre la línea.
3. Cada tipo de token de ANTLR se traduce al color correspondiente.

| Tipo de token | Color |
|---|---|
| Marcadores de sección | Magenta |
| Palabras reservadas | Azul |
| Tipos de dato | Verde azulado |
| Literales booleanos | Azul |
| Identificadores | Celeste |
| Números | Verde claro |
| Cadenas y caracteres | Naranja |
| Comentarios | Verde |
| Separadores | Amarillo |
| Errores léxicos | Rojo |

Efecto secundario útil: **al agregar una palabra reservada a la gramática, el editor la
colorea automáticamente** sin tocar el coloreador.

Tres detalles que hubo que resolver:

- RSyntaxTextArea exige que los tokens **cubran la línea completa sin huecos**. Por eso los
  espacios y comentarios viajan por el canal oculto en vez de descartarse con `skip`.
- Los caracteres que el lexer no reconoce dejarían un hueco; se rellenan como token de
  error, que además es justo lo que se quiere resaltar en rojo.
- El comentario de bloque `## ... ##` abarca varias líneas y RSyntaxTextArea sólo entrega
  una a la vez, así que su estado se propaga manualmente entre líneas.

---

## 7. Pila de procesos

 **ANTLR4 usa análisis LL(\*), que es descendente (top-down) y por lo tanto NO ejecuta
 shift ni reduce.** Esas operaciones pertenecen a un analizador LR, que es ascendente.

La simulación recorre el árbol ya construido con un `ParseTreeListener`:

- cada token encontrado se **apila** → `shift`
- al cerrar una regla se **desapilan** los símbolos que esa regla consumió y se apila el
  nombre de la regla en su lugar → `reduce`
- al terminar → `accept`

El resultado se comporta igual que la pila de un analizador ascendente. Para `>> 3 + 4;`:

| Paso | Operación | Pila |
|---|---|---|
| 1 | `shift 'MAIOR>'` | `[MAIOR>]` |
| 2 | `shift '>>'` | `[MAIOR>, >>]` |
| 3 | `shift '3'` | `[MAIOR>, >>, 3]` |
| 4 | `reduce expr -> 3` | `[MAIOR>, >>, expr]` |
| 5 | `shift '+'` | `[MAIOR>, >>, expr, +]` |
| 6 | `shift '4'` | `[MAIOR>, >>, expr, +, 4]` |
| 7 | `reduce expr -> 4` | `[MAIOR>, >>, expr, +, expr]` |
| 8 | `reduce expr -> expr + expr` | `[MAIOR>, >>, expr]` |
| 9 | `shift ';'` | `[MAIOR>, >>, expr, ;]` |
| 10 | `reduce imprimir -> >> expr ;` | `[MAIOR>, imprimir]` |
| … | … | … |
| 16 | `accept` | `[programa]` |

![Pila de procesos en la aplicacion](SS/pila.png)


Se guarda una copia completa de la pila en cada paso, para poder avanzar y retroceder sin
recalcular. Hay un tope de **4000 estados**
---

## 8. Traducción a PigLatin

`TraductorPigLatin` implementa `Visitante<String>`:
cada nodo reconstruye su propio texto y va traduciendo identificadores y palabras
reservadas mientras baja por el árbol. **No hay ningún `replace` sobre el código fuente.**

### 8.1 Reglas

**Ley de Consonantes** — si empieza con una o más consonantes, se mueven al final y se
agrega `ay`:

| Original | Traducción |
|---|---|
| `fuerza` | `uerzafay` |
| `tabla` | `ablatay` |
| `structura` | `ucturastray` |

**Ley de Vocales** — si empieza con vocal, se agrega `way`:

| Original | Traducción |
|---|---|
| `inicio` | `inicioway` |
| `archivo` | `archivoway` |
| `esto` | `estoway` |

**Ley Porcina** — funciones especiales:

| Original | Traducción |
|---|---|
| `<<` (leer) | `%OINK_OINK` |
| `>>` (imprimir) | `%OINK` |

Implementación: se busca la primera vocal; todo lo que está antes es el grupo de
consonantes que se mueve al final. Así funciona igual con una consonante (`fuerza`) que con
varias (`tres` → `estray`).

### 8.2 Qué se traduce y qué no

| Elemento | ¿Se traduce? |
|---|---|
| Identificadores | ✅ |
| Palabras reservadas | ✅ |
| Marcadores de sección | ✅ (`VARIABILES>` → `ARIABILESVay>`) |
| Símbolos y operadores | ❌ |
| Números | ❌ |
| Contenido de cadenas | ❌ |

**Marcadores de sección**

| Original | Traducción |
|---|---|
| `VARIABILES>` | `ARIABILESVay>` |
| `MUNERA>` | `UNERAMay>` |
| `MAIOR>` | `AIORMay>` |
| `FINIS` | `INISFay` |

Se aplica la Ley de Consonantes tratando la `V` como consonante y dejando el sufijo en
minúscula.

### 8.3 Verificación de fidelidad

Para comprobar que la traducción es fiel se lexan el original y la traducción y se compara
la secuencia de tokens que **no deben cambiar** (números, cadenas, caracteres, signos). Si
el traductor inventara, perdiera o reordenara algo, las secuencias no calzarían.

| Archivo | Tokens estructurales original | Traducción | Resultado |
|---|---|---|---|
| `ejemplo_completo.lat` | 255 | 255 | ✅ |
| `casos_auxiliar.lat` | 193 | 193 | ✅ |

Además se lexa la traducción para confirmar que **ninguna palabra reservada sobrevivió**: si
una quedara sin traducir, el lexer la reconocería como su token original en vez de como
identificador. Se probó con un archivo que usa las 23 palabras reservadas del lenguaje.

| Archivo | Identificadores | Palabras sin traducir |
|---|---|---|
| `todo_keywords.lat` | 97 | 0 |
| `ejemplo_completo.lat` | 171 | 0 |
| `casos_auxiliar.lat` | 160 | 0 |

---

## 9. Interfaz gráfica

Swing, organizada en un editor arriba y un panel de pestañas abajo.

| Clase | Responsabilidad |
|---|---|
| `VentanaPrincipal` | Ventana, menús, barra de herramientas y orquestación del análisis |
| `ColoreadorCodex` | `TokenMaker` alimentado por el lexer propio |
| `TemaEditor` | Paleta del área de código |
| `TemaOscuro` | Modo oscuro de todos los componentes de Swing |
| `IconosCodex` | Iconos de la barra, dibujados con Java2D |
| `ParserErrores` | Subrayado de errores sobre el propio código |
| `PanelErrores` | Tabla de errores con salto a la línea |
| `PanelTablaSimbolos` | Tabla de símbolos |
| `PanelPila` | Pila de procesos paso a paso |
| `GestorArchivos` | Abrir, guardar y exportar |

### 9.1 Modo oscuro sin depender de FlatLaf

El editor y los paneles propios se pintan solos, pero la barra de menú, las pestañas, los
botones, los encabezados de tabla y las barras de desplazamiento los dibuja el look and
feel. El que trae Java por defecto (Metal) los pinta en gris claro, y el resultado era una
ventana oscura con las orillas blancas.

### 9.2 Errores marcados sobre el código

`ParserErrores` extiende `AbstractParser` de RSyntaxTextArea y traduce la lista de errores
que ya produjo el compilador a marcas que la librería sabe dibujar: subrayado ondulado,
icono en el margen y tooltip al pasar el mouse. No vuelve a analizar nada.

El color distingue la fase, igual que en la tabla: rojo léxico, naranja sintáctico, amarillo
semántico.

![Errores marcados sobre el codigo](SS/erroresmarcados.png)


### 9.3 Otros detalles

- **Contadores en las pestañas** (`Errores (7)`, `Pila de procesos (589)`) para ver si hay
  contenido sin abrirlas.
- **Doble clic en la tabla de errores** salta a la línea correspondiente.
- **`Ctrl` + rueda del ratón** cambia el tamaño de letra del editor, entre 9 y 32 puntos.
- **Iconos dibujados por código** en vez de PNG

---

## 10. Errores detectados

### 10.1 Léxicos

Cualquier carácter que no pertenezca al lenguaje. Se reporta con línea, columna y lexema.

### 10.2 Sintácticos

Se capturan con un `BaseErrorListener` propio que reemplaza al de ANTLR, porque el que trae
por defecto imprime en inglés a consola sin registrar nada. Los mensajes incluyen los tokens
esperados en esa posición y la regla gramatical activa:

```
[Sintactico] Linea 4, Columna 1 -> No se esperaba 'MAIOR>'. Se esperaba: ';'
                                   (dentro de: declVariable)
```

### 10.3 Semánticos

| Validación | Ejemplo de mensaje |
|---|---|
| Variable no declarada | `La variable 'x' no ha sido declarada` |
| Redeclaración en el mismo ámbito | `Ya existe 'edad' en este ambito` |
| Tipo no definido | `El tipo 'Fantasma' no esta definido` |
| Asignación incompatible | `No se puede asignar textum a la variable 'x' de tipo numerus` |
| Pérdida de información | `...porque se perderia informacion` |
| Atributo repetido en `structura` | `El atributo 'nombre' esta repetido en la structura 'Persona'` |
| Atributo faltante en literal | `Falta asignar el atributo 'edad'; todos deben tener valor explicito` |
| Atributo inexistente | `La structura 'Persona' no tiene un atributo llamado 'apodo'` |
| Condición no booleana | `La condicion de 'si' debe ser bool, se recibio numerus` |
| Índice fuera de rango | `El indice 5 se sale del rango declarado (0 a 2)` |
| Cantidad de valores del arreglo | `se declaro de 3 elementos pero se inicializo con 2` |
| Operación inválida con `textum` | `El textum solo se puede concatenar con '+'` |
| Operandos lógicos no booleanos | `El operador '&&' requiere dos valores bool` |
| Función no declarada | `La funcion 'noExiste' no ha sido declarada` |
| Cantidad de argumentos | `espera 2 argumento(s) y se enviaron 1` |
| Tipo de argumento | `No se puede asignar textum al parametro 'a' de tipo numerus` |
| Retorno incorrecto | `No se puede asignar decimalis al retorno de 'f' de tipo numerus` |
| Falta retorno en algún camino | `no retorna un valor en todos los caminos posibles` |
| Código no rastreable | `nunca se va a ejecutar porque arriba ya hay un 'reddere'` |
| `perge`/`interrumpe` fuera de ciclo | `solo se puede usar dentro de un ciclo` |
| Declaración dentro de control | `No se pueden declarar variables dentro de estructuras de control` |
| Booleano sin tipo | `Falta el tipo en la declaracion de 'x'` |

**Retorno en todos los caminos.** Se determina recursivamente: un bloque retorna siempre si
contiene un `reddere`, o un `si` en el que **todas** las ramas retornan **y** existe la rama
por defecto. Los ciclos no cuentan, porque su condición podría ser falsa desde el inicio.

**Índices fuera de rango.** El enunciado pide reportar el error *"si la expresión se puede
evaluar"*. `EvaluadorConstantes` calcula el valor en tiempo de compilación cuando es posible:

- `arreglo[2 + 3]` evalúa a 5 → se valida contra el rango
- `arreglo[i]` depende de una variable → no se valida

---

## 11. Estructura del proyecto

67 clases Java organizadas por fase.

```
CodexLatinus/
├── pom.xml
├── README.md · MANUAL_TECNICO.md · MANUAL_USUARIO.md
├── entradas/                       Archivos .lat de prueba
└── src/main/
    ├── antlr4/com/usac/codexlatinus/parser/
    │   └── CodexLatinus.g4         Gramática (lexer + parser)
    └── java/com/usac/codexlatinus/
        ├── Main.java               Consola o interfaz según argumentos
        ├── Compilador.java         Fachada de todas las fases
        ├── ast/                    AST propio (36 clases)
        │   ├── Nodo.java · Tipo.java · Visitante.java
        │   ├── ConstructorAST.java · Programa.java
        │   └── declaraciones/ · instrucciones/ · expresiones/
        ├── simbolos/               Tabla de símbolos y ámbitos (6 clases)
        ├── semantico/              Verificación de tipos (2 clases)
        ├── traductor/              PigLatin (2 clases)
        ├── pila/                   Simulación de shift/reduce (2 clases)
        ├── grafico/                Generación DOT del AST
        ├── errores/                Modelo y listeners de errores (6 clases)
        └── ui/                     Interfaz Swing (10 clases)
```

## 12. Compilación

```bash
mvn clean package
```

Genera el lexer y el parser desde la gramática y produce
`target/codex-latinus-1.0.0.jar` (jar ejecutable con dependencias incluidas).

```bash
java -jar target/codex-latinus-1.0.0.jar                          # interfaz gráfica
java -jar target/codex-latinus-1.0.0.jar entradas/ejemplo.lat     # análisis por consola
```

### Formatos de la gráfica del AST

`GeneradorDot` exporta a **PNG** y a **SVG** (`GeneradorDot.Formato`). El PNG se muestra
dentro de la aplicación con un `ImageIcon`; el SVG se abre en el navegador, porque Swing no
puede dibujar SVG sin una librería adicional como Batik, y el navegador aporta zoom y
búsqueda de texto.

El SVG es el formato adecuado para árboles grandes: el AST de `casos_auxiliar.lat` produce
un PNG de 8323×635 px (182 KB) frente a un SVG de 112 KB que se genera 7 veces más rápido y
se puede acercar sin pérdida.

Para las gráficas del AST en PNG o SVG se requiere Graphviz instalado
(`sudo dnf install graphviz`). Sin él se genera igualmente el archivo `.dot`, que se puede
abrir en https://dreampuf.github.io/GraphvizOnline
