package ir;

import ir.identity.Compare;
import ir.identity.Opcode;
import ir.type.FunctionType;
import ir.type.LLVMType;
import ir.type.PointerType;
import ir.value.BasicBlock;
import ir.value.function.Function;
import ir.value.instruction.*;
import ir.value.Value;
import ir.value.instruction.change.CastInst;
import ir.value.instruction.cmp.CmpInst;
import ir.value.instruction.store.AllocaInst;
import ir.value.instruction.store.LoadInst;
import ir.value.instruction.store.StoreInst;
import ir.value.instruction.terminator.BranchInst;
import ir.value.instruction.terminator.ReturnInst;
import ir.value.instruction.terminator.UnreachableInst;

import java.util.Vector;

public class IRBuilder {
    LLVMContext llvmContext;
    //当前插入点所在的基本块
    BasicBlock block;
    //插入点关联的指令
    Instruction instruction;
    //指示是否使用受约束的浮点操作
    boolean IsFPConstrained;

    public IRBuilder(LLVMContext context){
        llvmContext = context;
    }

    public BasicBlock getBlock() {
        return block;
    }

    //设置目标块，指令将插入到目标块末尾
    public void setBlock(BasicBlock block) {
        this.block = block;
        instruction=null;
    }

    public Instruction getInstruction() {
        return instruction;
    }

    //设置目标指令，指令将加入到目标指令前
    public void setInstruction(Instruction instruction) {
        block=instruction.getParent();
        this.instruction = instruction;
    }

    // 设置插入点到指令后
    public void setInsertPointAfter(Instruction inst) {
        this.block = inst.getParent();
        this.instruction = inst.getNextInstruction();
    }

    //判断当前定位所处块是否是一个函数的入口快
    public boolean isFunctionEntry(Function function) {
        return block==function.entry;
    }

    //创造基本块
    public BasicBlock createBasicBlock(String name,Function function,BasicBlock insertBlock) {
        BasicBlock basicBlock;
        //默认插入到当前函数物理块尾
        if(insertBlock==null){
            basicBlock= new BasicBlock(llvmContext,name,function);
        }
        //插入到块前
        else
            basicBlock= new BasicBlock(llvmContext,name,function,insertBlock);
        return basicBlock;
    }

    //调用有参函数
    public Instruction createFunctionCall(Function function, SmallVector<Value> args,String name){
        if(instruction!=null)
            return CallInst.create((FunctionType) function.getValueType(),function,args,name,instruction);
        else
            return CallInst.create((FunctionType) function.getValueType(),function,args,name,block);
    }

    //调用无参函数
    public Instruction createFunctionCall(Function function,String name){
        if(instruction!=null)
            return CallInst.create((FunctionType) function.getValueType(),function,name,instruction);
        else
            return CallInst.create((FunctionType) function.getValueType(),function,name,block);
    }

    //创造phi指令
    public Instruction createPhiNode(LLVMType type,String name){
        if(instruction!=null)
            return PHINode.create(type,name,instruction);
        else
            return PHINode.create(type,name,block);
    }

    //加法指令
    public Instruction createAdd(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.Add,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.Add,left,right,name,block);
    }

    public Instruction createFAdd(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.FAdd,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.FAdd,left,right,name,block);
    }

    //减法指令
    public Instruction createSub(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.Sub,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.Sub,left,right,name,block);
    }

    public Instruction createFSub(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.FSub,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.FSub,left,right,name,block);
    }

    public Instruction createMul(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.Mul,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.Mul,left,right,name,block);
    }

    public Instruction createFMul(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.FMUL,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.FMUL,left,right,name,block);
    }

    //除法指令
    public Instruction createDiv(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.Div,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.Div,left,right,name,block);
    }

    public Instruction createFDiv(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.FDiv,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.FDiv,left,right,name,block);
    }

    //取模指令
    public Instruction createMod(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.Rem,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.Rem,left,right,name,block);
    }

    //异或
    public Value createXor(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.Xor,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.Xor,left,right,name,block);
    }

    //与
    public Value createAnd(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.And,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.And,left,right,name,block);
    }

    //或
    public Value createOr(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.Or,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.Or,left,right,name,block);
    }

    //左移
    public Value createLShl(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.Shl,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.Shl,left,right,name,block);
    }

    //算术右移
    public Value createAShr(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.AShr,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.AShr,left,right,name,block);
    }

    //逻辑右移
    public Value createLShr(Value left, Value right,String name){
        if(instruction!=null)
            return BinaryOperator.create(Opcode.LShr,left,right,name,instruction);
        else
            return BinaryOperator.create(Opcode.LShr,left,right,name,block);
    }

    //整数取负指令
    public Instruction createINeg(Value value,String name){
        if(instruction!=null)
            return UnaryInstruction.createINeg(value,name,instruction);
        else
            return UnaryInstruction.createINeg(value,name,block);
    }

    //浮点取负
    public Instruction createFNeg(Value value,String name){
        if(instruction!=null)
            return UnaryInstruction.createFNeg(value,name,instruction);
        else
            return UnaryInstruction.createFNeg(value,name,block);
    }

    //取反
    public Instruction createNot(Value value,String name){
        if(instruction!=null)
            return UnaryInstruction.createNot(value,name,instruction);
        else
            return UnaryInstruction.createNot(value,name,block);
    }

    //判断相等
    public Instruction createICmpEq(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.ICmp,Compare.EQ,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.ICmp,Compare.EQ,left,right,name,block);
    }

    public Instruction createFCmpEq(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.FCmp,Compare.FEQ,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.FCmp,Compare.FEQ,left,right,name,block);
    }

    //判断不相等
    public Instruction createINEq(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.ICmp,Compare.NEQ,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.ICmp,Compare.NEQ,left,right,name,block);
    }

    public Instruction createFNEq(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.FCmp,Compare.FNEQ,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.FCmp,Compare.FNEQ,left,right,name,block);
    }

    //大于
    public Instruction createIGt(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.ICmp,Compare.SGT,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.ICmp,Compare.SGT,left,right,name,block);
    }

    public Instruction createFGt(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.FCmp,Compare.FSGT,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.FCmp,Compare.FSGT,left,right,name,block);
    }

    //大于等于
    public Instruction createIGe(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.ICmp,Compare.SGE,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.ICmp,Compare.SGE,left,right,name,block);
    }

    public Instruction createFGe(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.FCmp,Compare.FSGE,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.FCmp,Compare.FSGE,left,right,name,block);
    }

    //小于
    public Instruction createILt(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.ICmp,Compare.SLT,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.ICmp,Compare.SLT,left,right,name,block);
    }

    public Instruction createFLt(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.FCmp,Compare.FSLT,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.FCmp,Compare.FSLT,left,right,name,block);
    }

    //小于等于
    public Instruction createILe(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.ICmp,Compare.SLE,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.ICmp,Compare.SLE,left,right,name,block);
    }

    public Instruction createFLe(Value left,Value right,String name){
        if(instruction!=null)
            return CmpInst.create(Opcode.FCmp,Compare.FSLE,left,right,name,instruction);
        else
            return CmpInst.create(Opcode.FCmp,Compare.FSLE,left,right,name,block);
    }

    //考虑存gep，以免每次使用新建,待优化
    //创造指针
    //type是基指针指向的元素的类型，address是基指针
    public GetElementPtrInst createGep(LLVMType type, Value address,SmallVector<Value> vector,String name,boolean needReduceDimension,boolean isArg){
        if(instruction!=null)
            return GetElementPtrInst.create(type,address,vector,name,instruction,needReduceDimension,isArg);
        else
            return GetElementPtrInst.create(type,address,vector,name,block,needReduceDimension,isArg);
    }

    //内存分配
    public AllocaInst createAlloca(Function function,LLVMType type, String name){
        //如果入口快的第一条非alloca指令为空，那么直接插入到入口块尾部
        if(function.notAlloca!=null)
            return new AllocaInst(type,name,function.notAlloca);
        else
            return new AllocaInst(type,name,function.entry);
    }

    //存储指令
    public Instruction createStore(Value value,Value address){
        if(instruction!=null)
            return new StoreInst(value,address,instruction);
        else
            return new StoreInst(value,address,block);
    }

    //取值指令
    public Instruction createLoad(LLVMType type,Value address,String name){
        if(instruction!=null)
            return new LoadInst(type,address,name,instruction);
        else
            return new LoadInst(type,address,name,block);
    }

    //无条件跳转
    public Instruction createBr(BasicBlock ifTrue) {
        if(instruction!=null)
            return BranchInst.create(ifTrue,instruction);
        else
            return BranchInst.create(ifTrue,block);
    }

    //有条件跳转
    public Instruction createBr(BasicBlock ifTrue,BasicBlock ifFalse,Value cond) {
        if(instruction!=null)
            return BranchInst.create(ifTrue,ifFalse,cond,instruction);
        else
            return BranchInst.create(ifTrue,ifFalse,cond,block);
    }

    //有返回值的return
    public Instruction createReturn(Value value) {
        if(instruction!=null)
            return ReturnInst.create(llvmContext,value,instruction);
        else
            return ReturnInst.create(llvmContext,value,block);
    }

    //无返回值的return
    public Instruction createReturn( ) {
        return ReturnInst.create(llvmContext,block);
    }

    //无法到达指令
    public Instruction createUnreachable() {
        if(instruction!=null)
            return UnreachableInst.create(llvmContext,instruction);
        else
            return UnreachableInst.create(llvmContext,block);
    }

    //不改变位模式的类型转换
    public Value createBitCast(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.BitCast,name,instruction);
        else
            return CastInst.create(value,type,Opcode.BitCast,name,block);
    }

    //浮点扩展
    public Value createFPEx(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.FPExt,name,instruction);
        else
            return CastInst.create(value,type,Opcode.FPExt,name,block);
    }

    //浮点->整数
    public Instruction createFPToSI(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.FPToInt,name,instruction);
        else
            return CastInst.create(value,type,Opcode.FPToInt,name,block);
    }

    //浮点截断
    public Value createFPTrunc(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.FPTrunc,name,instruction);
        else
            return CastInst.create(value,type,Opcode.FPTrunc,name,block);
    }

    //整数->指针
    public Value createIntToPtr(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.IntToPtr,name,instruction);
        else
            return CastInst.create(value,type,Opcode.IntToPtr,name,block);
    }

    //整数->浮点
    public Instruction createIToFP(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.IntToFP,name,instruction);
        else
            return CastInst.create(value,type,Opcode.IntToFP,name,block);
    }

    //指针->整数
    public Value createPtrToInt(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.PtrToInt,name,instruction);
        else
            return CastInst.create(value,type,Opcode.PtrToInt,name,block);
    }

    //整数扩展,高位补符号位
    public Value createSExt(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.SExt,name,instruction);
        else
            return CastInst.create(value,type,Opcode.SExt,name,block);
    }

    //整数截断
    public Value createTrunc(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.Trunc,name,instruction);
        else
            return CastInst.create(value,type,Opcode.Trunc,name,block);
    }

    //整数扩展，高位补零
    public Value createZExt(LLVMType type,Value value,String name) {
        if(instruction!=null)
            return CastInst.create(value,type,Opcode.ZExt,name,instruction);
        else
            return CastInst.create(value,type,Opcode.ZExt,name,block);
    }


}
