grammar CodexLatinus;

/* =========================================================================
   Codex Latinus - Práctica 1 OLC2
   USAC - Centro Universitario de Occidente
   Gramática combinada (lexer + parser) para ANTLR4
   NOTA: el lenguaje es CASE SENSITIVE.
   ========================================================================= */

/* ==========================  PARSER  ================================= */

programa
    : seccionVariables? seccionMunera? seccionMaior EOF
    ;

/* ---------------------- Sección VARIABILES> --------------------------- */

seccionVariables
    : SEC_VARIABILES declaracionGlobal*
    ;

declaracionGlobal
    : declStructura
    | declArreglo
    | declVariable
    ;

/* ---------------------- Sección MUNERA> ------------------------------- */

seccionMunera
    : SEC_MUNERA funcion*
    ;

/* ---------------------- Sección MAIOR> -------------------------------- */

seccionMaior
    : SEC_MAIOR instruccion* FINIS_MAY PYC
    ;

/* ======================= ESTRUCTURAS ================================== */

declStructura
    : STRUCTURA ID LLAVE_A campoStructura* LLAVE_C FINIS PYC
    ;

/* Campos de estructura: SIEMPRE separados por ';' (confirmado con el auxiliar,
   la forma con comas del enunciado original quedo descartada).

   El tipo booleano se escribe 'bool' (esto activo : bool;). La forma sin tipo
   (esto activo : verum;) se sigue reconociendo aqui a proposito, pero se
   reporta como error semantico: ver ValidadorFormaBooleana. Reconocerla evita
   una cascada de errores sintacticos y produce un mensaje entendible. */
campoStructura
    : ESTO ID DOSP (VERUM | FALSUS) PYC                          # campoBoolSinTipo
    | ESTO ID DOSP tipo PYC                                      # campoSimple
    | SERIES ID (COR_A expr COR_C)? DOSP tipo PYC                # campoSeries
    ;

/* Literal de estructura:  { nombre: "X", edad: 999 }  */
literalStructura
    : LLAVE_A (campoValor (COMA campoValor)*)? LLAVE_C
    ;

/* Valor de un campo dentro de un literal de estructura.

   El caso especial confirmado por el auxiliar es la reserva de arreglo:
       animales: Animal[7]
   donde la dimension se da al declarar la VARIABLE, no al definir la structura.
   NO se acepta  animales: Animal[7] { ... }  (solo la reserva, sin inicializar).

   Para tipos primitivos (numeros: numerus[5]) hace falta una alternativa propia,
   porque 'numerus' es palabra reservada y no puede aparecer en una expresion.
   Para tipos de usuario (Animal[7]) el texto es identico a un acceso a arreglo,
   asi que cae en campoValorExpr y se distingue en el analisis semantico
   consultando si el campo fue declarado con 'series' en la structura. */
campoValor
    : ID DOSP tipoPrimitivo COR_A expr COR_C   # campoValorArregloPrim
    | ID DOSP literalStructura                 # campoValorStructura
    | ID DOSP expr                             # campoValorExpr
    ;

tipoPrimitivo
    : NUMERUS
    | DECIMALIS
    | TEXTUM
    | LITTERA
    | BOOL
    ;

/* ======================= DECLARACIONES =============================== */

declVariable
    // Forma sin tipo (esto x : verum;). Se reconoce pero se rechaza como error
    // semantico: el ingeniero indico que el lenguaje debe quedar tipado.
    : ESTO ID DOSP (VERUM | FALSUS) PYC                          # varBoolSinTipo
    // El auxiliar confirmo que estas declaraciones "terminan con los }", sin ';'.
    // Se deja el ';' opcional porque en otra respuesta del mismo chat el ejemplo
    // aparece con ';' y no fue corregido. Aceptar ambas no rompe nada.
    | ESTO ID DOSP ID literalStructura PYC?                      # varStructura
    | ESTO ID DOSP tipo expr? PYC                                # varSimple
    ;

declArreglo
    : SERIES ID COR_A expr COR_C DOSP tipo listaValores? PYC     # arregloTipado
    // FORMA RECHAZADA: el arreglo booleano ahora se escribe con el tipo
    //   series valores[2] : bool {verum, falsus};
    // La version sin tipo se reconoce aqui solo para reportar un error claro.
    | SERIES ID COR_A expr COR_C DOSP listaValores PYC           # arregloSinTipo
    ;

listaValores
    : LLAVE_A (valorLista (COMA valorLista)*)? LLAVE_C
    ;

valorLista
    : expr
    | literalStructura
    ;

tipo
    : tipoPrimitivo
    | ID          // tipo definido por el usuario (structura)
    ;

/* ========================= FUNCIONES ================================= */

funcion
    : ACTIO ID PAR_A parametros? PAR_C
      LLAVE_A bloqueVariables? instruccion* LLAVE_C FINIS PYC    # funcionActio
    | RATIO tipo ID PAR_A parametros? PAR_C
      LLAVE_A bloqueVariables? instruccion* LLAVE_C FINIS PYC    # funcionRatio
    ;

parametros
    : parametro (COMA parametro)*
    ;

parametro
    : ESTO ID DOSP tipo
    ;

/* Bloque local de variables:  VARIABILES[ ... ]
   Admite estructuras locales ademas de variables y arreglos (confirmado con el
   auxiliar). Es el UNICO lugar de una funcion donde se puede declarar: dentro
   de un si/dum/per no esta permitido, y eso se valida en el analisis semantico. */
bloqueVariables
    : VAR_BLOCK (declStructura | declArreglo | declVariable)* COR_C
    ;

/* ======================== INSTRUCCIONES ============================== */

instruccion
    : declArreglo                # instDeclArreglo
    | declVariable               # instDeclVariable
    | asignacion                 # instAsignacion
    | incDec PYC                 # instIncDec
    | sentenciaSi                # instSi
    | sentenciaDum               # instDum
    | sentenciaFacere            # instFacere
    | sentenciaPer               # instPer
    | PERGE PYC                  # instPerge
    | INTERRUMPE PYC             # instInterrumpe
    | reddere                    # instReddere
    | imprimir                   # instImprimir
    | leer                       # instLeer
    | llamadaFuncion PYC         # instLlamada
    ;

asignacion
    : accesor IGUAL expr PYC                # asignacionSimple
    // Igual que varStructura: el auxiliar confirmo que termina con '}'.
    // El ';' se acepta opcionalmente por tolerancia.
    | accesor IGUAL literalStructura PYC?   # asignacionStructura
    ;

/* accesor:  id  |  id[expr]  |  id.attr  |  id.attr[expr]  ... */
accesor
    : ID sufijoAcceso*
    ;

sufijoAcceso
    : PUNTO ID                   # sufijoAtributo
    | COR_A expr COR_C           # sufijoIndice
    ;

incDec
    : accesor (INCR | DECR)
    ;

/* ---------------------- Condicionales -------------------------------- */

sentenciaSi
    : SI PAR_A expr PAR_C LLAVE_A instruccion* LLAVE_C
      ramaAliterSi*
      ramaAliter?
      FINIS PYC
    ;

ramaAliterSi
    : ALITER PAR_A expr PAR_C LLAVE_A instruccion* LLAVE_C
    ;

ramaAliter
    : ALITER LLAVE_A instruccion* LLAVE_C
    ;

/* ------------------------- Ciclos ------------------------------------ */

sentenciaDum
    : DUM PAR_A expr PAR_C LLAVE_A instruccion* LLAVE_C FINIS PYC
    ;

sentenciaFacere
    : FACERE LLAVE_A instruccion* LLAVE_C DUM PAR_A expr PAR_C PYC
    ;

sentenciaPer
    : PER PAR_A perInit PYC expr PYC perActualizacion PAR_C
      LLAVE_A instruccion* LLAVE_C (FINIS PYC?)?
    ;

perInit
    : ESTO ID DOSP tipo expr     # perInitDecl
    | accesor IGUAL expr         # perInitAsig
    ;

perActualizacion
    : incDec                     # perActIncDec
    | accesor IGUAL expr         # perActAsig
    ;

/* ---------------------- Retorno / E-S -------------------------------- */

reddere
    : REDDERE expr? PYC
    ;

imprimir
    : IMPRIMIR expr (IMPRIMIR expr)* PYC
    ;

leer
    : accesor LEER               # leerVariable
    | LEER                       # leerSimple
    ;

llamadaFuncion
    : ID PAR_A argumentos? PAR_C
    ;

argumentos
    : expr (COMA expr)*
    ;

/* ======================== EXPRESIONES ================================ */

expr
    : PAR_A expr PAR_C                                # exprAgrupacion
    | accesor (INCR | DECR)                           # exprIncDec
    | (MENOS | NON) expr                              # exprUnaria
    | expr (POR | DIV) expr                           # exprMulDiv
    | expr (MAS | MENOS) expr                         # exprSumRes
    | expr (MENORI | MAYORI | MENOR | MAYOR) expr     # exprRelacional
    | expr (IGUALDAD | DIFERENTE) expr                # exprIgualdad
    | expr AND expr                                   # exprAnd
    | expr OR expr                                    # exprOr
    | llamadaFuncion                                  # exprLlamada
    | accesor                                         # exprAccesor
    | ENTERO                                          # exprEntero
    | DECIMAL                                         # exprDecimal
    | CADENA                                          # exprCadena
    | CARACTER                                        # exprCaracter
    | VERUM                                           # exprVerum
    | FALSUS                                          # exprFalsus
    ;

/* ===========================  LEXER  ================================= */

/* --- Marcadores de sección (deben ir ANTES de las palabras reservadas) */
SEC_VARIABILES : 'VARIABILES>' ;
SEC_MUNERA     : 'MUNERA>'     ;
SEC_MAIOR      : 'MAIOR>'      ;
VAR_BLOCK      : 'VARIABILES[' ;
FINIS_MAY      : 'FINIS'       ;

/* --- Palabras reservadas (minúsculas: case sensitive) --- */
ESTO       : 'esto'       ;
SERIES     : 'series'     ;
STRUCTURA  : 'structura'  ;
FINIS      : 'finis'      ;
SI         : 'si'         ;
ALITER     : 'aliter'     ;
DUM        : 'dum'        ;
FACERE     : 'facere'     ;
PER        : 'per'        ;
PERGE      : 'perge'      ;
INTERRUMPE : 'interrumpe' ;
ACTIO      : 'actio'      ;
RATIO      : 'ratio'      ;
REDDERE    : 'reddere'    ;
VERUM      : 'verum'      ;
FALSUS     : 'falsus'     ;
NON        : 'non'        ;

/* --- Tipos primitivos --- */
NUMERUS    : 'numerus'    ;
DECIMALIS  : 'decimalis'  ;
TEXTUM     : 'textum'     ;
LITTERA    : 'littera'    ;
BOOL       : 'bool'       ;

/* --- Operadores de dos caracteres (antes que los de uno) --- */
INCR       : '++' ;
DECR       : '--' ;
IGUALDAD   : '==' ;
DIFERENTE  : '!=' ;
MENORI     : '<=' ;
MAYORI     : '>=' ;
AND        : '&&' ;
OR         : '||' ;
IMPRIMIR   : '>>' ;
LEER       : '<<' ;

/* --- Operadores de un caracter --- */
MAS        : '+'  ;
MENOS      : '-'  ;
POR        : '*'  ;
DIV        : '/'  ;
MENOR      : '<'  ;
MAYOR      : '>'  ;
IGUAL      : '='  ;

/* --- Signos de agrupación y puntuación --- */
PAR_A      : '('  ;
PAR_C      : ')'  ;
LLAVE_A    : '{'  ;
LLAVE_C    : '}'  ;
COR_A      : '['  ;
COR_C      : ']'  ;
PYC        : ';'  ;
COMA       : ','  ;
DOSP       : ':'  ;
PUNTO      : '.'  ;

/* --- Literales --- */
DECIMAL    : [0-9]+ '.' [0-9]+ ;
ENTERO     : [0-9]+ ;
CADENA     : '"' ( ESC_SEQ | ~["\\\r\n] )* '"' ;
CARACTER   : '\'' ( ESC_SEQ | ~['\\\r\n] ) '\'' ;

fragment ESC_SEQ : '\\' ["'\\nrt] ;

/* --- Identificadores --- */
ID         : [a-zA-Z_] [a-zA-Z_0-9]* ;

/* --- Comentarios y espacios --- */
/* Van al canal oculto en vez de descartarse: el parser los sigue ignorando
   (CommonTokenStream solo lee el canal por defecto), pero el coloreador de la
   interfaz necesita verlos para pintar la linea completa sin huecos. */
COMENTARIO_BLOQUE : '##' .*? '##' -> channel(HIDDEN) ;
COMENTARIO_LINEA  : '//' ~[\r\n]* -> channel(HIDDEN) ;
WS                : [ \t\r\n\u000C]+ -> channel(HIDDEN) ;
