# Codex Latinus

Práctica 1 — Organización de Lenguajes y Compiladores 2
Universidad de San Carlos de Guatemala · Centro Universitario de Occidente
Segundo semestre 2026  
  Luis ALejandro Regalado - 202131920  
Compilador y traductor del lenguaje **Codex Latinus** (latín) a **PigLatin**,
implementado en Java con ANTLR4.

---

## Documentación

- **[Manual técnico](MANUAL_TECNICO.md)** — tecnologías, diagrama de clases, gramática,
  tabla de compatibilidad de tipos y detalle de cada fase del compilador.
- **[Manual de usuario](MANUAL_USUARIO.md)** — cómo usar el IDE y guía del lenguaje.
- `capturas/` — imágenes que usan los manuales. Ver `capturas/README.md` para la lista
  de capturas pendientes y cómo tomarlas.

---

## Qué hace

- Analiza código Codex Latinus y reporta errores **léxicos, sintácticos y semánticos**
- Construye y grafica el **AST** (PNG o SVG) y la **tabla de símbolos**
- Muestra la **pila de procesos** paso a paso, con navegación hacia adelante y atrás
- Traduce a **PigLatin** recorriendo el AST y exporta a `.pig`
- Editor con **coloreado de sintaxis generado por el lexer propio**

---

## Cómo abrirlo en IntelliJ IDEA

1. `File > Open...`
2. Selecciona la carpeta **`CodexLatinus`** (la que contiene el `pom.xml`), no un archivo suelto.
3. IntelliJ detecta el `pom.xml` y pregunta si confías en el proyecto → **Trust Project**.
4. Espera a que Maven descargue las dependencias.
5. `View > Tool Windows > Maven` → **Lifecycle > package**, o desde la terminal:

```bash
mvn clean package
```

Esto genera el lexer y el parser desde la gramática y produce
`target/codex-latinus-1.0.0.jar` (jar ejecutable con dependencias incluidas).

### Plugin recomendado

Instala **ANTLR v4** desde `Settings > Plugins`. Da resaltado de sintaxis en el archivo
`.g4` y, con clic derecho sobre una regla → *Test Rule*, permite probar la gramática
visualmente sin recompilar todo.

### Si IntelliJ marca en rojo `com.usac.codexlatinus.parser`

Es normal antes de la primera compilación: esas clases todavía no existen.
Corre `mvn generate-sources` y luego clic derecho sobre
`target/generated-sources/antlr4` → **Mark Directory as > Generated Sources Root**.

---

## Cómo ejecutarlo

```bash
java -jar target/codex-latinus-1.0.0.jar                          # interfaz gráfica
java -jar target/codex-latinus-1.0.0.jar entradas/ejemplo_completo.lat   # por consola
```

Sin argumentos abre la ventana; con un archivo analiza en la terminal.

### Opcional: Graphviz

Para exportar la gráfica del AST a PNG o SVG:

```bash
sudo dnf install graphviz      # Fedora
sudo apt install graphviz      # Ubuntu / Debian
```

Sin Graphviz el programa genera igualmente el archivo `.dot`, que se puede abrir en
[dreampuf.github.io/GraphvizOnline](https://dreampuf.github.io/GraphvizOnline).

---

## Estructura del proyecto

67 clases Java organizadas por fase del compilador.

```
CodexLatinus/
├── pom.xml
├── README.md · MANUAL_TECNICO.md · MANUAL_USUARIO.md
├── capturas/                        Imágenes de los manuales
├── entradas/                        Archivos .lat de prueba
└── src/main/
    ├── antlr4/com/usac/codexlatinus/parser/
    │   └── CodexLatinus.g4          Gramática (lexer + parser)
    └── java/com/usac/codexlatinus/
        ├── Main.java                Consola o interfaz según argumentos
        ├── Compilador.java          Fachada: orquesta todas las fases
        │
        ├── ast/                     AST propio (36 clases)
        │   ├── Nodo.java            Base: getEtiqueta() + getHijos() + aceptar()
        │   ├── Tipo.java            Sistema de tipos y jerarquía de conversión
        │   ├── Visitante.java       Patrón visitante (semántico y traductor)
        │   ├── ConstructorAST.java  Parse tree de ANTLR → AST propio
        │   ├── Programa.java        Raíz del árbol
        │   ├── declaraciones/       Variables, arreglos, structuras, funciones
        │   ├── instrucciones/       Asignación, si, ciclos, E/S, retorno
        │   └── expresiones/         Literales, operaciones, accesos, llamadas
        │
        ├── simbolos/                Tabla de símbolos
        │   ├── Ambito.java          Ámbito con encadenamiento al padre
        │   ├── TablaSimbolos.java   Pila de ámbitos + historial + structuras
        │   ├── Simbolo.java         Base abstracta
        │   ├── SimboloVariable.java Variables, parámetros y arreglos
        │   ├── SimboloFuncion.java  Firma y parámetros
        │   └── SimboloStructura.java Atributos del tipo definido por el usuario
        │
        ├── semantico/
        │   ├── AnalizadorSemantico.java  Verificación de tipos, ámbitos y retornos
        │   └── EvaluadorConstantes.java  Valores en tiempo de compilación
        │
        ├── traductor/
        │   ├── PigLatin.java            Leyes de consonantes, vocales y porcina
        │   └── TraductorPigLatin.java   Recorre el AST y genera el .pig
        │
        ├── pila/
        │   ├── EstadoPila.java          Foto de la pila en cada paso
        │   └── RegistradorPila.java     Simula shift/reduce con listeners
        │
        ├── grafico/
        │   └── GeneradorDot.java        Gráfica del AST en PNG y SVG
        │
        ├── errores/
        │   ├── TipoError.java           Léxico, sintáctico o semántico
        │   ├── ErrorCompilacion.java    Un error con línea, columna y lexema
        │   ├── ListaErrores.java        Colección compartida por las fases
        │   ├── ErroresLexicos.java      Listener del lexer
        │   ├── ErroresSintacticos.java  Listener del parser, con tokens esperados
        │   └── ValidadorFormaBooleana.java  Exige el tipo `bool`
        │
        └── ui/                          Interfaz Swing
            ├── VentanaPrincipal.java    Ventana, menús, análisis
            ├── ColoreadorCodex.java     Coloreado desde el lexer propio
            ├── TemaEditor.java          Paleta del editor
            ├── TemaOscuro.java          Modo oscuro de toda la ventana
            ├── IconosCodex.java         Iconos vectoriales (Java2D)
            ├── ParserErrores.java       Subrayado de errores sobre el código
            ├── PanelErrores.java        Tabla de errores
            ├── PanelTablaSimbolos.java  Tabla de símbolos
            ├── PanelPila.java           Pila de procesos paso a paso
            └── GestorArchivos.java      Abrir / guardar / exportar
```

---

## Estado de avance

- [x] Gramática completa del lenguaje (ANTLR4)
- [x] Análisis léxico con reporte de errores en español
- [x] Análisis sintáctico con reporte de errores y tokens esperados
- [x] AST propio + visitor constructor
- [x] Tabla de símbolos con manejo de ámbitos
- [x] Análisis semántico (type checking, retornos, código no rastreable, rangos)
- [x] Gráfica del AST en PNG y SVG (Graphviz)
- [x] Gráfica de la tabla de símbolos
- [x] Gráfica de la pila de procesos (simulada con listeners)
- [x] Interfaz gráfica en modo oscuro
- [x] Coloreado de código desde el lexer propio
- [x] Gestión de archivos (`.lat` abrir/guardar, `.pig` exportar)
- [x] Traducción a PigLatin recorriendo el AST
- [x] Documentación técnica ([MANUAL_TECNICO.md](MANUAL_TECNICO.md))
- [x] Manual de usuario ([MANUAL_USUARIO.md](MANUAL_USUARIO.md))

### Archivos de prueba

| Archivo | Resultado esperado |
|---|---|
| `ejemplo_completo.lat` | 0 errores |
| `casos_auxiliar.lat` | 0 errores — cubre cada regla confirmada por el auxiliar |
| `con_errores.lat` | 7 errores léxicos y sintácticos |
| `errores_semanticos.lat` | 29 errores semánticos, uno por cada validación |
| `booleano_sin_tipo.lat` | 3 errores (booleanos sin `bool`) |

---


## Detalles de implementación

- El lenguaje es **case sensitive**: `FINIS` (cierra `MAIOR>`) y `finis`
  (cierra bloques) son tokens distintos.
- `VARIABILES>`, `MUNERA>`, `MAIOR>` y `VARIABILES[` son tokens atómicos, para
  que no choquen con los operadores `>` y `>>`.
- Los espacios y comentarios viajan por el **canal oculto** de ANTLR en vez de
  descartarse con `skip`: el parser los sigue ignorando, pero el coloreador
  necesita verlos para pintar cada línea completa sin huecos.
- En `campoValor`, la reserva `Animal[7]` con un tipo de usuario es
  indistinguible sintácticamente de un acceso a arreglo. Se resuelve en el
  análisis semántico consultando si el campo fue declarado con `series`.
  Para tipos primitivos (`conteos: numerus[3]`) sí hay una alternativa propia,
  porque `numerus` es palabra reservada y no puede aparecer en una expresión.
- El `;` tras un literal de estructura se acepta de forma opcional: el auxiliar
  confirmó que no lleva, pero en otra respuesta del mismo chat aparece con `;`
  sin corregir. Aceptar ambas no rompe nada.
- Declarar una `structura` dentro de un `si`/`dum` se rechaza ya en sintaxis,
  porque `declStructura` sólo existe en `VARIABILES>` y en `VARIABILES[ ]`.
- Las formas de booleano sin tipo (`esto x : verum;`) siguen **reconociéndose**
  en la gramática, pero `ValidadorFormaBooleana` las reporta como error
  semántico. Se hace así para dar un mensaje entendible en vez de una cascada
  de errores sintácticos. Si el auxiliar aceptara ambas formas, basta con poner
  `PERMITIR_SIN_TIPO = true` en esa clase.
- El `textum` sólo admite `+`, ni siquiera para comparar, siguiendo el enunciado
  al pie de la letra. Si se decidiera permitir `==` entre dos `textum`, se cambia
  `PERMITIR_COMPARAR_TEXTUM = true` en `AnalizadorSemantico`.
- El `.gitignore` ignora los `.png` que genera el programa, pero tiene una excepción
  (`!capturas/*.png`) para que las imágenes de los manuales sí se suban al repositorio.
- La apariencia **no depende de FlatLaf**. `TemaOscuro` lo usa si está en el
  classpath, y si no recolorea Metal con un tema propio, de modo que la ventana
  queda oscura de todas formas. Al arrancar informa cuál aplicó.