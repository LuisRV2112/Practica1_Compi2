# Codex Latinus

Práctica 1 — Organización de Lenguajes y Compiladores 2
Universidad de San Carlos de Guatemala · Centro Universitario de Occidente
Segundo semestre 2026

Compilador y traductor del lenguaje **Codex Latinus** (latín) a **PigLatin**,
implementado en Java con ANTLR4.

---

## Cómo abrirlo en IntelliJ IDEA

1. `File > Open...`
2. Selecciona la carpeta **`CodexLatinus`** (la que contiene el `pom.xml`), no un archivo suelto.
3. IntelliJ detecta el `pom.xml` y pregunta si confías en el proyecto → **Trust Project**.
4. Espera a que Maven descargue las dependencias (barra de progreso abajo a la derecha).
5. `View > Tool Windows > Maven` → **Lifecycle > package**, o desde la terminal:

```bash
mvn clean package
```

Esto genera el lexer y el parser desde la gramática y produce
`target/codex-latinus-1.0.0.jar` (jar ejecutable con dependencias incluidas).

### Plugin recomendado

Instala **ANTLR v4** desde `Settings > Plugins`. Te da resaltado de sintaxis
en el archivo `.g4` y, con clic derecho sobre una regla → *Test Rule*, puedes
probar la gramática visualmente sin recompilar todo.

### Si IntelliJ marca en rojo `com.usac.codexlatinus.parser`

Es normal antes de la primera compilación: esas clases todavía no existen.
Corre `mvn generate-sources` y luego clic derecho sobre
`target/generated-sources/antlr4` → **Mark Directory as > Generated Sources Root**.

---

## Cómo ejecutarlo

Desde IntelliJ: abre `Main.java`, ve a `Run > Edit Configurations...` y en
**Program arguments** pon `entradas/ejemplo_completo.lat`. Luego corre.

Desde la terminal:

```bash
java -jar target/codex-latinus-1.0.0.jar entradas/ejemplo_completo.lat
java -jar target/codex-latinus-1.0.0.jar entradas/con_errores.lat
```

---

## Estructura del proyecto

```
CodexLatinus/
├── pom.xml
├── entradas/
│   ├── ejemplo_completo.lat     Cubre TODAS las construcciones del enunciado
│   └── con_errores.lat          Errores léxicos y sintácticos a propósito
└── src/main/
    ├── antlr4/com/usac/codexlatinus/parser/
    │   └── CodexLatinus.g4      Gramática (lexer + parser)
    └── java/com/usac/codexlatinus/
        ├── Main.java             Ejecutor de consola
        ├── Compilador.java       Fachada: orquesta todas las fases
        ├── ast/                   AST propio
        │   ├── Nodo.java          Base: getEtiqueta() + getHijos() + aceptar()
        │   ├── Tipo.java          Sistema de tipos y jerarquía de conversión
        │   ├── Visitante.java     Patrón visitante (semántico y traductor)
        │   ├── ConstructorAST.java  Parse tree de ANTLR -> AST propio
        │   ├── Programa.java
        │   ├── declaraciones/
        │   ├── instrucciones/
        │   └── expresiones/
        ├── grafico/
        │   └── GeneradorDot.java  Gráfica del AST en Graphviz
        └── errores/
            ├── TipoError.java
            ├── ErrorCompilacion.java
            ├── ListaErrores.java
            ├── ErroresLexicos.java
            └── ErroresSintacticos.java
```

---

## Estado de avance

- [x] Gramática completa del lenguaje (ANTLR4)
- [x] Análisis léxico con reporte de errores en español
- [x] Análisis sintáctico con reporte de errores y tokens esperados
- [x] AST propio + visitor constructor
- [x] Gráfica del AST (Graphviz)
- [ ] Tabla de símbolos con manejo de ámbitos
- [ ] Análisis semántico (type checking, retornos, código no rastreable)
- [ ] Interfaz gráfica (editor con coloreado, gestión de archivos)
- [ ] Gráfica de la tabla de símbolos
- [ ] Gráfica de la pila de reglas del analizador
- [ ] Traducción a PigLatin recorriendo el AST
- [ ] Documentación técnica y manual de usuario

---

## Reglas confirmadas con el auxiliar

Todo lo siguiente está resuelto en el chat del curso y ya aplicado en la gramática.
El archivo `entradas/casos_auxiliar.lat` cubre cada caso y debe analizarse con 0 errores.

| Tema | Regla confirmada |
|---|---|
| Punto y coma | Obligatorio en todas las instrucciones **excepto** la lectura `<<` |
| Saltos de línea | Se ignoran; lo que cierra la instrucción es el `;` |
| Campos de `structura` | Separados por `;`, nunca por `,` |
| Valores por defecto en `structura` | **No permitidos** al definir la estructura |
| Literal de estructura | Termina con `}` (sin `;` ni `finis`) |
| Arreglo | Sólo `series id[n] : tipo {valores};` — la dimensión va junto al id |
| Arreglo booleano | `series valores[2] : {verum, falsus};` — sin palabra de tipo |
| Arreglo dentro de `structura` | Se declara sin dimensión: `series animales : Animal;` |
| Reserva de arreglo en el literal | `animales: Animal[7]` — sin lista de inicialización |
| Estructuras locales | Permitidas, sólo dentro del bloque `VARIABILES[ ]` de la función |
| Retorno de funciones | Puede ser un tipo `structura`, no sólo primitivos |
| Relacionales | `==`, `!=`, `<`, `>`, `>=`, `<=` |
| **Booleanos** | **El lenguaje quedó tipado: siempre `bool`** (indicación del ingeniero) |
| Acceso encadenado | `a.b.c`, `a[i].b`, `a.b[i].c` — sin límite de profundidad |
| `++` / `--` | Válidos en cualquier parte, no sólo en el ciclo `per` |
| Pila de procesos | Se **simula** con listeners; ANTLR4 es LL(*) top-down y no hace shift/reduce |
| Coloreado de código | Debe salir del lexer/parser propio, no de un plugin |

### Detalles de implementación

- El lenguaje es **case sensitive**: `FINIS` (cierra `MAIOR>`) y `finis`
  (cierra bloques) son tokens distintos.
- `VARIABILES>`, `MUNERA>`, `MAIOR>` y `VARIABILES[` son tokens atómicos, para
  que no choquen con los operadores `>` y `>>`.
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
  de errores sintácticos. Si el auxiliar terminara aceptando ambas formas,
  basta con poner `PERMITIR_SIN_TIPO = true` en esa clase.
