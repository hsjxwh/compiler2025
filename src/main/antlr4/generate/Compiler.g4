grammar Compiler;

prog:compUnit+ EOF;

//文件的组成模块
compUnit:compUnit (decl|funcDef)
        |funcDef
        |decl
        ;

//声明标识符，包括常量和变量
decl:constDecl
    |varDecl
    ;

//函数的声明和定义
funcDef:funcType IDENT '(' funcFParams? ')' block
    ;

//形参列表
funcFParams:funcFParam (',' funcFParam)*
        ;

//单个形参
funcFParam:bType IDENT ('[' ']'('[' exp ']')*)?
        ;

//语句块
block:'{' blockItem* '}'
    ;

//语句块的组成部分
blockItem:decl
        |stmt
        ;

//非声明定义语句
stmt:lVal '=' exp ';'                               #Assign
    |exp? ';'                                       #StmtExp
    |block                                          #StmtBlock
    |'if' '(' cond ')' stmt ('else' stmt)?          #IfElse
    |'while' '(' cond ')' stmt                      #While
    |'break' ';'                                    #Break
    |'continue' ';'                                 #Continue
    |'return' exp? ';'                              #Return
    ;

//条件判断
cond:lOrExp
    ;

//或运算，或者更加里层的结构
lOrExp:lAndExp              #LOrNotOr
    |l_value=lOrExp '||' r_value=lAndExp    #LOr
    ;

//与运算，或者更加内层的结构
lAndExp:eqExp               #LAndNotAnd
    |l_value=lAndExp '&&'r_value= eqExp     #LAnd
    ;

 //判断是否相等或者更加里层
eqExp:relExp                    #EqNotEq
    |l_value=eqExp op=('=='|'!=') r_value=relExp   #Eq
    ;

//关系判断或者表达式
relExp:addExp                               #RelNotRel
    |l_value=relExp op=('<'|'>'|'<='|'>=') r_value=addExp      #Rel
    ;

//函数返回值
funcType:'void'
        |'int'
        |'float'
        ;

//整型常量标识符声明定义
constDecl:'const' bType constDef (',' constDef)* ';'
        ;

//整形变量标识符的声明和定义
varDecl:bType varDef (',' varDef)*';'
        ;

//整形变量标识符的定义和定义
varDef:IDENT ('[' constExp ']')* '=' initVal
    |IDENT ('[' constExp ']')*
    ;

//变量赋值的=中的值
initVal:exp
    |'{' (initVal (',' initVal)*)? '}';

//标识符的类型
bType:'int'
    |'float'
    ;

//整型常量表示夫的定义和赋值
constDef:IDENT ('[' constExp ']')* '=' constInitVal
        ;

//常量数值，里面使用的标识符均为常量标识符，不包括{}
constExp:addExp
        ;

//常量可能为的值，包括{}
constInitVal:constExp
            |'{' ( constInitVal (',' constInitVal)*)? '}'
            ;

//最外层加减表达式或直接内层
addExp:mulExp                                   #AddExpNoAdd
    |l_value=addExp op=('+'|'-') r_value=mulExp #AddSub
    ;

//乘除余表达式或直接内层
mulExp:unaryExp                                         #MulDivExpNoMulDiv
    |l_value=mulExp op=('*'|'/'|'%') r_value=unaryExp   #MulDivExp
    ;

//较内层的运算表达式
unaryExp:primaryExp                     #PrimaryE
        |IDENT '(' funcRParams? ')'     #FunctionCall
        |op=unaryOp unaryExp            #UnaryOperator
        ;

//最内层表达式
primaryExp:'(' exp ')' #Inside
        |lVal          #Var
        |number        #Num
        ;

//实参列表
funcRParams:exp (',' exp)*
        ;

//单目运算符
unaryOp:'+'
        |'-'
        |'!'
        ;

//表达式
exp:addExp
    ;

//标识符
lVal:IDENT ('[' exp ']')*
    ;

//数值
number:FLOAT_CONST    #FloatConst
    |INT_CONST    #IntConst
    ;


//浮点数数值
FLOAT_CONST:DECIMAL_FLOATING_CONSTANT
        |HEXADECIMAL_FLOATING_CONSTANT
        ;
//整数数值
INT_CONST:DECIMAL_CONST
        |OCTAL_CONST
        |HEXADECIMAL_CONST
        ;
VOID : 'void' ;
INT : 'int' ;
FLOAT : 'float' ;
IF : 'if' ;
ELSE : 'else' ;
WHILE : 'while' ;
BREAK : 'break' ;
CONTINUE : 'continue' ;
RETURN : 'return' ;
CONST : 'const' ;
 //标识符
IDENT:IDENTIFIER_NONDIGIT(IDENTIFIER_NONDIGIT|DIGIT)*
        ;

//跳过无意义字符
WS:[ \t\r\n]+ -> skip;



//不包括0的十进制整数
fragment DECIMAL_CONST:NONZERO_DIGIT DIGIT*;
//八进制整数
fragment OCTAL_CONST:'0' OCTAL_DIGIT*;
//十六进制整数
fragment HEXADECIMAL_CONST:HEXADECIMAL_PREFIX HEXADECIMAL_DIGIT+;
//十进制浮点数
fragment DECIMAL_FLOATING_CONSTANT:FRACTIONAL_CONSTANT EXPONENT_PART?
                                |DIGIT_SEQUENCE EXPONENT_PART
                                ;
//有小数点的浮点数前缀
fragment FRACTIONAL_CONSTANT:DIGIT_SEQUENCE? '.' DIGIT_SEQUENCE
                            |DIGIT_SEQUENCE '.'
                            ;
//十六进制浮点数
fragment HEXADECIMAL_FLOATING_CONSTANT:HEXADECIMAL_PREFIX HEXADECIMAL_FRACTIONAL_CONSTANT BINARY_EXPONENT_PART
                                    |HEXADECIMAL_PREFIX HEXADECIMAL_DIGIT_SEQUENCE BINARY_EXPONENT_PART
                                    ;
//有小数点的十六进制浮点数
fragment HEXADECIMAL_FRACTIONAL_CONSTANT:HEXADECIMAL_DIGIT_SEQUENCE? '.' HEXADECIMAL_DIGIT_SEQUENCE
                                    |HEXADECIMAL_DIGIT_SEQUENCE '.'
                                    ;

//十六进制数字序列，有？
fragment HEXADECIMAL_DIGIT_SEQUENCE:HEXADECIMAL_DIGIT+;
//十进制科学计数法后缀，有？
fragment BINARY_EXPONENT_PART:'p' SIGN? DIGIT_SEQUENCE
                            |'P' SIGN? DIGIT_SEQUENCE;
//十进制数字序列
fragment DIGIT_SEQUENCE:DIGIT+;
//十六进制  科学计数法后最
fragment EXPONENT_PART:'E' SIGN? DIGIT_SEQUENCE
                    |'e' SIGN? DIGIT_SEQUENCE;
//科学计数法中后缀指数的正负
fragment SIGN:'+'|'-';
//单个十进制数字
fragment DIGIT:[0-9];
//单个字符
fragment IDENTIFIER_NONDIGIT:[a-zA-Z_];
//单个十进制非零数字
fragment NONZERO_DIGIT:[1-9];
//单个八进制数字
fragment OCTAL_DIGIT:[0-7];
//十六进制数字前缀
fragment HEXADECIMAL_PREFIX:'0X'|'0x';
//单个十六进制数字
fragment HEXADECIMAL_DIGIT:[0-9A-Fa-f];
SL_COMMENT:'//'.*?'\n' ->skip;
DOC_COMMENT:'/*'.*?'*/' ->skip;


LPAREN : '(' ;
RPAREN : ')' ;
COMMA : ',' ;
LBRACK : '[' ;
RBRACK : ']' ;
LBRACE : '{' ;
RBRACE : '}' ;
ASSIGN : '=' ;
SEMI : ';' ;
OR : '||' ;
AND : '&&' ;
EQUAL_EQUAL : '==' ;
NOT_EQUAL : '!=' ;
LT : '<' ;
GT : '>' ;
LE : '<=' ;
GE : '>=' ;
ADD : '+' ;
SUB : '-' ;
MUL : '*' ;
DIV : '/' ;
MOD : '%' ;
BANG : '!' ;

