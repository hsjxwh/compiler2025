// Generated from E:/ideaTry/Compiler2025-gogogo/src/main/java/g4/Compiler.g4 by ANTLR 4.13.2
package g4;
import org.antlr.v4.runtime.tree.ParseTreeListener;

/**
 * This interface defines a complete listener for a parse tree produced by
 * {@link CompilerParser}.
 */
public interface CompilerListener extends ParseTreeListener {
	/**
	 * Enter a parse tree produced by {@link CompilerParser#prog}.
	 * @param ctx the parse tree
	 */
	void enterProg(CompilerParser.ProgContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#prog}.
	 * @param ctx the parse tree
	 */
	void exitProg(CompilerParser.ProgContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#compUnit}.
	 * @param ctx the parse tree
	 */
	void enterCompUnit(CompilerParser.CompUnitContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#compUnit}.
	 * @param ctx the parse tree
	 */
	void exitCompUnit(CompilerParser.CompUnitContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#decl}.
	 * @param ctx the parse tree
	 */
	void enterDecl(CompilerParser.DeclContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#decl}.
	 * @param ctx the parse tree
	 */
	void exitDecl(CompilerParser.DeclContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#funcDef}.
	 * @param ctx the parse tree
	 */
	void enterFuncDef(CompilerParser.FuncDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#funcDef}.
	 * @param ctx the parse tree
	 */
	void exitFuncDef(CompilerParser.FuncDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#funcFParams}.
	 * @param ctx the parse tree
	 */
	void enterFuncFParams(CompilerParser.FuncFParamsContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#funcFParams}.
	 * @param ctx the parse tree
	 */
	void exitFuncFParams(CompilerParser.FuncFParamsContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#funcFParam}.
	 * @param ctx the parse tree
	 */
	void enterFuncFParam(CompilerParser.FuncFParamContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#funcFParam}.
	 * @param ctx the parse tree
	 */
	void exitFuncFParam(CompilerParser.FuncFParamContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#block}.
	 * @param ctx the parse tree
	 */
	void enterBlock(CompilerParser.BlockContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#block}.
	 * @param ctx the parse tree
	 */
	void exitBlock(CompilerParser.BlockContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#blockItem}.
	 * @param ctx the parse tree
	 */
	void enterBlockItem(CompilerParser.BlockItemContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#blockItem}.
	 * @param ctx the parse tree
	 */
	void exitBlockItem(CompilerParser.BlockItemContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 */
	void enterStmt(CompilerParser.StmtContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 */
	void exitStmt(CompilerParser.StmtContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#cond}.
	 * @param ctx the parse tree
	 */
	void enterCond(CompilerParser.CondContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#cond}.
	 * @param ctx the parse tree
	 */
	void exitCond(CompilerParser.CondContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#lOrExp}.
	 * @param ctx the parse tree
	 */
	void enterLOrExp(CompilerParser.LOrExpContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#lOrExp}.
	 * @param ctx the parse tree
	 */
	void exitLOrExp(CompilerParser.LOrExpContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#lAndExp}.
	 * @param ctx the parse tree
	 */
	void enterLAndExp(CompilerParser.LAndExpContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#lAndExp}.
	 * @param ctx the parse tree
	 */
	void exitLAndExp(CompilerParser.LAndExpContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#eqExp}.
	 * @param ctx the parse tree
	 */
	void enterEqExp(CompilerParser.EqExpContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#eqExp}.
	 * @param ctx the parse tree
	 */
	void exitEqExp(CompilerParser.EqExpContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#relExp}.
	 * @param ctx the parse tree
	 */
	void enterRelExp(CompilerParser.RelExpContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#relExp}.
	 * @param ctx the parse tree
	 */
	void exitRelExp(CompilerParser.RelExpContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#funcType}.
	 * @param ctx the parse tree
	 */
	void enterFuncType(CompilerParser.FuncTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#funcType}.
	 * @param ctx the parse tree
	 */
	void exitFuncType(CompilerParser.FuncTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#constDecl}.
	 * @param ctx the parse tree
	 */
	void enterConstDecl(CompilerParser.ConstDeclContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#constDecl}.
	 * @param ctx the parse tree
	 */
	void exitConstDecl(CompilerParser.ConstDeclContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#varDecl}.
	 * @param ctx the parse tree
	 */
	void enterVarDecl(CompilerParser.VarDeclContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#varDecl}.
	 * @param ctx the parse tree
	 */
	void exitVarDecl(CompilerParser.VarDeclContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#varDef}.
	 * @param ctx the parse tree
	 */
	void enterVarDef(CompilerParser.VarDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#varDef}.
	 * @param ctx the parse tree
	 */
	void exitVarDef(CompilerParser.VarDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#initVal}.
	 * @param ctx the parse tree
	 */
	void enterInitVal(CompilerParser.InitValContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#initVal}.
	 * @param ctx the parse tree
	 */
	void exitInitVal(CompilerParser.InitValContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#bType}.
	 * @param ctx the parse tree
	 */
	void enterBType(CompilerParser.BTypeContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#bType}.
	 * @param ctx the parse tree
	 */
	void exitBType(CompilerParser.BTypeContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#constDef}.
	 * @param ctx the parse tree
	 */
	void enterConstDef(CompilerParser.ConstDefContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#constDef}.
	 * @param ctx the parse tree
	 */
	void exitConstDef(CompilerParser.ConstDefContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#constExp}.
	 * @param ctx the parse tree
	 */
	void enterConstExp(CompilerParser.ConstExpContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#constExp}.
	 * @param ctx the parse tree
	 */
	void exitConstExp(CompilerParser.ConstExpContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#constInitVal}.
	 * @param ctx the parse tree
	 */
	void enterConstInitVal(CompilerParser.ConstInitValContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#constInitVal}.
	 * @param ctx the parse tree
	 */
	void exitConstInitVal(CompilerParser.ConstInitValContext ctx);
	/**
	 * Enter a parse tree produced by the {@code AddExpNoAdd}
	 * labeled alternative in {@link CompilerParser#addExp}.
	 * @param ctx the parse tree
	 */
	void enterAddExpNoAdd(CompilerParser.AddExpNoAddContext ctx);
	/**
	 * Exit a parse tree produced by the {@code AddExpNoAdd}
	 * labeled alternative in {@link CompilerParser#addExp}.
	 * @param ctx the parse tree
	 */
	void exitAddExpNoAdd(CompilerParser.AddExpNoAddContext ctx);
	/**
	 * Enter a parse tree produced by the {@code AddSub}
	 * labeled alternative in {@link CompilerParser#addExp}.
	 * @param ctx the parse tree
	 */
	void enterAddSub(CompilerParser.AddSubContext ctx);
	/**
	 * Exit a parse tree produced by the {@code AddSub}
	 * labeled alternative in {@link CompilerParser#addExp}.
	 * @param ctx the parse tree
	 */
	void exitAddSub(CompilerParser.AddSubContext ctx);
	/**
	 * Enter a parse tree produced by the {@code MulDivExp}
	 * labeled alternative in {@link CompilerParser#mulExp}.
	 * @param ctx the parse tree
	 */
	void enterMulDivExp(CompilerParser.MulDivExpContext ctx);
	/**
	 * Exit a parse tree produced by the {@code MulDivExp}
	 * labeled alternative in {@link CompilerParser#mulExp}.
	 * @param ctx the parse tree
	 */
	void exitMulDivExp(CompilerParser.MulDivExpContext ctx);
	/**
	 * Enter a parse tree produced by the {@code MulDivExpNoMulDiv}
	 * labeled alternative in {@link CompilerParser#mulExp}.
	 * @param ctx the parse tree
	 */
	void enterMulDivExpNoMulDiv(CompilerParser.MulDivExpNoMulDivContext ctx);
	/**
	 * Exit a parse tree produced by the {@code MulDivExpNoMulDiv}
	 * labeled alternative in {@link CompilerParser#mulExp}.
	 * @param ctx the parse tree
	 */
	void exitMulDivExpNoMulDiv(CompilerParser.MulDivExpNoMulDivContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#unaryExp}.
	 * @param ctx the parse tree
	 */
	void enterUnaryExp(CompilerParser.UnaryExpContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#unaryExp}.
	 * @param ctx the parse tree
	 */
	void exitUnaryExp(CompilerParser.UnaryExpContext ctx);
	/**
	 * Enter a parse tree produced by the {@code Inside}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 */
	void enterInside(CompilerParser.InsideContext ctx);
	/**
	 * Exit a parse tree produced by the {@code Inside}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 */
	void exitInside(CompilerParser.InsideContext ctx);
	/**
	 * Enter a parse tree produced by the {@code Var}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 */
	void enterVar(CompilerParser.VarContext ctx);
	/**
	 * Exit a parse tree produced by the {@code Var}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 */
	void exitVar(CompilerParser.VarContext ctx);
	/**
	 * Enter a parse tree produced by the {@code Num}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 */
	void enterNum(CompilerParser.NumContext ctx);
	/**
	 * Exit a parse tree produced by the {@code Num}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 */
	void exitNum(CompilerParser.NumContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#funcRParams}.
	 * @param ctx the parse tree
	 */
	void enterFuncRParams(CompilerParser.FuncRParamsContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#funcRParams}.
	 * @param ctx the parse tree
	 */
	void exitFuncRParams(CompilerParser.FuncRParamsContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#unaryOp}.
	 * @param ctx the parse tree
	 */
	void enterUnaryOp(CompilerParser.UnaryOpContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#unaryOp}.
	 * @param ctx the parse tree
	 */
	void exitUnaryOp(CompilerParser.UnaryOpContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#exp}.
	 * @param ctx the parse tree
	 */
	void enterExp(CompilerParser.ExpContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#exp}.
	 * @param ctx the parse tree
	 */
	void exitExp(CompilerParser.ExpContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#lVal}.
	 * @param ctx the parse tree
	 */
	void enterLVal(CompilerParser.LValContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#lVal}.
	 * @param ctx the parse tree
	 */
	void exitLVal(CompilerParser.LValContext ctx);
	/**
	 * Enter a parse tree produced by {@link CompilerParser#number}.
	 * @param ctx the parse tree
	 */
	void enterNumber(CompilerParser.NumberContext ctx);
	/**
	 * Exit a parse tree produced by {@link CompilerParser#number}.
	 * @param ctx the parse tree
	 */
	void exitNumber(CompilerParser.NumberContext ctx);
}