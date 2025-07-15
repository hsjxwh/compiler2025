package antlr4.generate;// Generated from E:/ideaTry/Compiler2025-gogogo/src/main/antlr4/generate/Compiler.g4 by ANTLR 4.13.2
import org.antlr.v4.runtime.tree.ParseTreeVisitor;

/**
 * This interface defines a complete generic visitor for a parse tree produced
 * by {@link CompilerParser}.
 *
 * @param <T> The return type of the visit operation. Use {@link Void} for
 * operations with no return type.
 */
public interface CompilerVisitor<T> extends ParseTreeVisitor<T> {
	/**
	 * Visit a parse tree produced by {@link CompilerParser#prog}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitProg(CompilerParser.ProgContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#compUnit}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCompUnit(CompilerParser.CompUnitContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#decl}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitDecl(CompilerParser.DeclContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#funcDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFuncDef(CompilerParser.FuncDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#funcFParams}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFuncFParams(CompilerParser.FuncFParamsContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#funcFParam}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFuncFParam(CompilerParser.FuncFParamContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#block}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlock(CompilerParser.BlockContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#blockItem}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBlockItem(CompilerParser.BlockItemContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Assign}
	 * labeled alternative in {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAssign(CompilerParser.AssignContext ctx);
	/**
	 * Visit a parse tree produced by the {@code StmtExp}
	 * labeled alternative in {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitStmtExp(CompilerParser.StmtExpContext ctx);
	/**
	 * Visit a parse tree produced by the {@code StmtBlock}
	 * labeled alternative in {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitStmtBlock(CompilerParser.StmtBlockContext ctx);
	/**
	 * Visit a parse tree produced by the {@code IfElse}
	 * labeled alternative in {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitIfElse(CompilerParser.IfElseContext ctx);
	/**
	 * Visit a parse tree produced by the {@code While}
	 * labeled alternative in {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitWhile(CompilerParser.WhileContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Break}
	 * labeled alternative in {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBreak(CompilerParser.BreakContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Continue}
	 * labeled alternative in {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitContinue(CompilerParser.ContinueContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Return}
	 * labeled alternative in {@link CompilerParser#stmt}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitReturn(CompilerParser.ReturnContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#cond}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitCond(CompilerParser.CondContext ctx);
	/**
	 * Visit a parse tree produced by the {@code LOrNotOr}
	 * labeled alternative in {@link CompilerParser#lOrExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLOrNotOr(CompilerParser.LOrNotOrContext ctx);
	/**
	 * Visit a parse tree produced by the {@code LOr}
	 * labeled alternative in {@link CompilerParser#lOrExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLOr(CompilerParser.LOrContext ctx);
	/**
	 * Visit a parse tree produced by the {@code LAndNotAnd}
	 * labeled alternative in {@link CompilerParser#lAndExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLAndNotAnd(CompilerParser.LAndNotAndContext ctx);
	/**
	 * Visit a parse tree produced by the {@code LAnd}
	 * labeled alternative in {@link CompilerParser#lAndExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLAnd(CompilerParser.LAndContext ctx);
	/**
	 * Visit a parse tree produced by the {@code EqNotEq}
	 * labeled alternative in {@link CompilerParser#eqExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEqNotEq(CompilerParser.EqNotEqContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Eq}
	 * labeled alternative in {@link CompilerParser#eqExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitEq(CompilerParser.EqContext ctx);
	/**
	 * Visit a parse tree produced by the {@code RelNotRel}
	 * labeled alternative in {@link CompilerParser#relExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRelNotRel(CompilerParser.RelNotRelContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Rel}
	 * labeled alternative in {@link CompilerParser#relExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitRel(CompilerParser.RelContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#funcType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFuncType(CompilerParser.FuncTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#constDecl}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConstDecl(CompilerParser.ConstDeclContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#varDecl}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVarDecl(CompilerParser.VarDeclContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#varDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVarDef(CompilerParser.VarDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#initVal}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInitVal(CompilerParser.InitValContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#bType}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitBType(CompilerParser.BTypeContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#constDef}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConstDef(CompilerParser.ConstDefContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#constExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConstExp(CompilerParser.ConstExpContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#constInitVal}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitConstInitVal(CompilerParser.ConstInitValContext ctx);
	/**
	 * Visit a parse tree produced by the {@code AddExpNoAdd}
	 * labeled alternative in {@link CompilerParser#addExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAddExpNoAdd(CompilerParser.AddExpNoAddContext ctx);
	/**
	 * Visit a parse tree produced by the {@code AddSub}
	 * labeled alternative in {@link CompilerParser#addExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitAddSub(CompilerParser.AddSubContext ctx);
	/**
	 * Visit a parse tree produced by the {@code MulDivExp}
	 * labeled alternative in {@link CompilerParser#mulExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMulDivExp(CompilerParser.MulDivExpContext ctx);
	/**
	 * Visit a parse tree produced by the {@code MulDivExpNoMulDiv}
	 * labeled alternative in {@link CompilerParser#mulExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitMulDivExpNoMulDiv(CompilerParser.MulDivExpNoMulDivContext ctx);
	/**
	 * Visit a parse tree produced by the {@code PrimaryE}
	 * labeled alternative in {@link CompilerParser#unaryExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitPrimaryE(CompilerParser.PrimaryEContext ctx);
	/**
	 * Visit a parse tree produced by the {@code FunctionCall}
	 * labeled alternative in {@link CompilerParser#unaryExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFunctionCall(CompilerParser.FunctionCallContext ctx);
	/**
	 * Visit a parse tree produced by the {@code UnaryOperator}
	 * labeled alternative in {@link CompilerParser#unaryExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitUnaryOperator(CompilerParser.UnaryOperatorContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Inside}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitInside(CompilerParser.InsideContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Var}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitVar(CompilerParser.VarContext ctx);
	/**
	 * Visit a parse tree produced by the {@code Num}
	 * labeled alternative in {@link CompilerParser#primaryExp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitNum(CompilerParser.NumContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#funcRParams}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFuncRParams(CompilerParser.FuncRParamsContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#unaryOp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitUnaryOp(CompilerParser.UnaryOpContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#exp}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitExp(CompilerParser.ExpContext ctx);
	/**
	 * Visit a parse tree produced by {@link CompilerParser#lVal}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitLVal(CompilerParser.LValContext ctx);
	/**
	 * Visit a parse tree produced by the {@code FloatConst}
	 * labeled alternative in {@link CompilerParser#number}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitFloatConst(CompilerParser.FloatConstContext ctx);
	/**
	 * Visit a parse tree produced by the {@code IntConst}
	 * labeled alternative in {@link CompilerParser#number}.
	 * @param ctx the parse tree
	 * @return the visitor result
	 */
	T visitIntConst(CompilerParser.IntConstContext ctx);
}