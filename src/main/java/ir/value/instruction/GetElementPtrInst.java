package ir.value.instruction;

import asm.*;
import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.SmallVector;
import ir.identity.Opcode;
import ir.type.ArrayType;
import ir.type.LLVMType;
import ir.type.PointerType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.ConstantInt;
import ir.value.constant.GlobalVariable;
import ir.value.function.Argument;
import ir.value.instruction.store.AllocaInst;

//GEP类型指令，计算一个内存地址，此GEP类型指令在函数体内，动态计算地址，索引可以是变量
public class GetElementPtrInst extends Instruction{
    //基指针指向的元素类型
    private LLVMType sourceType;
    //计算后指向的元素类型
    private LLVMType targetType;

    //复制构造函数，从现有的gep指令创建副本
    GetElementPtrInst(GetElementPtrInst copyGEP){
        super(copyGEP.getType(), Opcode.GetElementPtr, copyGEP.getNumberUseOperate());
        sourceType = copyGEP.getSourceType();
        targetType = copyGEP.getTargetType();
        copyOperand(copyGEP.getOperandsList());
        setSubClassData(copyGEP.getSubClassData());
    }

    /*
        构造函数：
            LLVMType type基指针指向的原始数据类型
            Value value,计算地址的基指针,其类型必须是一个指针类型 (PointerType)
            SmallVector<Value> vector， 用于计算地址偏移量的索引列表
            unsigned Values，操作数的数量
            String name，GEP指令的命名
    */

    GetElementPtrInst(LLVMType type, Value value, SmallVector<Value> vector, String name, Instruction insertBefore,boolean needReduceDimension,boolean isArg){
        //+1的原因是个数一个基指针加多个索引
        super(getGEPReturnType(value,needReduceDimension,isArg),Opcode.GetElementPtr,vector.getSize()+1,insertBefore);
        sourceType=type;
        targetType=getIndexedType(type, vector);
        init(value,vector,name);
    }

    GetElementPtrInst(LLVMType type, Value value, SmallVector<Value> vector, String name, BasicBlock block,boolean needReduceDimension,boolean isArg){
        super(getGEPReturnType(value,needReduceDimension,isArg),Opcode.GetElementPtr,1+vector.getSize(),block);
        sourceType=type;
        targetType=getIndexedType(type, vector);
        init(value,vector,name);
    }

//    GetElementPtrInst( Value value, SmallVector<Value> vector, String name, BasicBlock block){
//        super(getGEPReturnType(value),AsmOpcode.GetElementPtr,vector.getSize(),block);
//        sourceType=((PointerType)value.getType()).getPointType();
//        targetType=getIndexedType(type, vector);
//        init(value,vector,name);
//    }

    //获取中条指令的返回值类型，gep指令必须返回指针类型
    public static LLVMType getGEPReturnType(Value value,boolean needReduceDimension,boolean isArg){
        LLVMType type = value.getType();
        if(needReduceDimension&&!isArg)
            if(value instanceof GetElementPtrInst getElementPtrInst){
                type=type.getLlvmContext().getPointerType(((ArrayType)getElementPtrInst.getTargetType()).getContainedType());
            }
            else if(value.getType() instanceof PointerType pointerType){
                LLVMType pointType=pointerType.getPointType();
                if(pointType instanceof ArrayType arrayType){
                    type=type.getLlvmContext().getPointerType(arrayType.getContainedType());
                }
                else
                    type=type.getLlvmContext().getPointerType(pointType);
            }
        if(!(type instanceof PointerType))
            throw new IllegalArgumentException("GEP指令的返回值需要是指针类类型");
        return type;
    }

    //计算在给定类型上连续应用索引后的最终类型
    public static LLVMType getIndexedType(LLVMType baseType,SmallVector<Value> indices){
        if(indices.isEmpty())
            return baseType;
        //第一个索引是对基指针的偏移，跳过
        //跳过的原因是传来的baseType是基指针偏移后的真正的类型
        for(int i=1;i<indices.getSize();i++){
            baseType=getTypeAtIndex(baseType);
            if(baseType==null)
                throw new IllegalArgumentException("索引维数错误");
        }
        return baseType;
    }

    //如果type是聚合类，如数组，返回她的元素的type，否则返回空
    public static LLVMType getTypeAtIndex(LLVMType type){
        if(type instanceof ArrayType arrayType){
            return arrayType.getContainedType();
        }
        return null;
    }


    void init(Value value,SmallVector<Value> vector,String name){
        initOperand(value,0);
        Value[] values=vector.getContains();
        initOperand(values,1);
        setName(name);
    }

    public static GetElementPtrInst create(LLVMType type,Value ptr,SmallVector<Value> vector,String name,Instruction insertBefore,boolean needReduceDimension,boolean isArg){
        return new GetElementPtrInst(type,ptr,vector,name,insertBefore,needReduceDimension, isArg);
    }

    public static GetElementPtrInst create(LLVMType type,Value ptr,SmallVector<Value> vector,String name,BasicBlock insertAtEnd,boolean needReduceDimension,boolean isArg){
        return new GetElementPtrInst(type,ptr,vector,name,insertAtEnd,needReduceDimension,isArg);
    }

    public LLVMType getSourceType() {
        return sourceType;
    }

    public LLVMType getTargetType() {
        return targetType;
    }

    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        //gep指令永远返回的是一个地址,由于用途一般是
        //  （1）取值，会用load指令得到地址对应的值，因此整个地址只是临时的
        //  （2）参数，会将地址结果存到参数寄存器或者指定栈空间，因此整个地址临时
        //  （3）赋值运算的左右之值，需要注意是赋值表达式左值的时候，地址不能是临时的，因为它的右边也可能需要获取一个gep指令得到的地址对应的值
        //基址
        Value address=getOperand(0);
        //内容是提供的地址空间的基址，计算过程中加上偏移，相当于当前gep指令的结果
        VirtualRegister storeAddressRegister;
        //可能是一个全局标识符标签
        switch (address) {
            case GlobalVariable getGlobalVariable -> {
                VirtualRegister virtualRegister = new VirtualRegister(function.getVirRegister(), 0, getGlobalVariable);
                virtualRegister.isAboutGlobalIdent=true;
                preInstruction = Tool.loadGlobalAddress(block, getGlobalVariable, virtualRegister, preInstruction);
                //取偏移标签基址偏移位置为0的值
                storeAddressRegister=new VirtualRegister(function.getVirRegister(), 0, virtualRegister,0,this);
                storeAddressRegister.isAboutGlobalIdent=true;
            }
            //否则可能是alloc分配的地址空间的基址
            case AllocaInst allocaInst -> {
                VirtualRegister allocAddress = address.getVirtualRegister();
                //获取alloc分配空间的基址，偏移量为0，新建是为了防止修改原来alloc分配的地址的基址，然后再根据索引来更新偏移
                storeAddressRegister = new VirtualRegister(function.getVirRegister(), 0, allocAddress.getPhysicRegister(), allocAddress.getStackPosition(), this);
                //由于局部数组分配不会在代码中显示分配数组的大小，所以应该在第一条使用他的偏移的位置来调整偏移
                if (allocAddress.needAdjustAddress) {
                    storeAddressRegister.needAdjustAddress = true;
                    storeAddressRegister.isAllocAddress = true;
                    storeAddressRegister.allocSize = allocAddress.allocSize;
                    allocAddress.needAdjustAddress = false;
                }
            }
            //或者另外一条gep指令的结果
            case GetElementPtrInst getElementPtrInst -> {
                //对于全局标签的基址和局部数据的基址需要采用不同的方式
                VirtualRegister baseAddress = address.getVirtualRegister();
                //不为空说明是局部数组的基址且其偏移都是常量计算的结果的情况
                if (baseAddress.getPhysicRegister() != null) {
                    storeAddressRegister = new VirtualRegister(function.getVirRegister(), 0, baseAddress.getPhysicRegister(), baseAddress.stackPosition, this);
                }
                //不为空可能基址是数据基址(可能是局部数组、也可能是全局标签基址)加上偏移再利用add指令加上某条指令计算的结果，也可能只是基于全局标签基址的偏移
                else {
                    storeAddressRegister = new VirtualRegister(function.getVirRegister(), 0, baseAddress, baseAddress.stackPosition, this);
                }
                if(baseAddress.isAboutGlobalIdent)
                    storeAddressRegister.isAboutGlobalIdent=true;
            }
            //参数
            case Argument argument -> {
                VirtualRegister argAddress = argument.getVirtualRegister();
                storeAddressRegister=new VirtualRegister(function.getVirRegister(),argAddress.getType(),argAddress.getPhysicRegister(),argAddress.getStackPosition(),this);
            }
            case null, default -> throw new IllegalArgumentException("gep指令没有这种基址");
        }
        //在第一次遇到索引是某条非局部常量以及非全局数组常量指令的计算结果的时候置为true
        //获取的地址都是某块数据空间或者某块数据空间的指定基址，也就是当前要访问的空间的基址，即最低地址，因此计算偏移需要每次用加法
        boolean indexHasInstRes=false;
        //当前索引对应的数组维度的子元素类型
        LLVMType indexType=sourceType;
        //索引要么是一个整数立即数，要么是一条指令的计算结果
        for(int i=1;i<numberUseOperate;i++){
            Value indexV=getOperand(i);
            //索引
            int index=0;
            if(indexV instanceof ConstantInt constantInt){
                index=constantInt.getValue();
                if(indexType instanceof ArrayType arrayType){
                    storeAddressRegister.stackPosition+=arrayType.getSmallestElementSize()*4*index;
                }
                else{
                    storeAddressRegister.stackPosition+=index*4;
                }
            }
            //否则是ssa值或者一条指令的结果2
            else{
                PhysicRegister t6=AsmGenerate.pool.get(Register.t6);
                VirtualRegister offset=indexV.getVirtualRegister();
                //当是基于寄存器进行偏移计算的时候，需要将已经计算好的地址加载到新的空间中，然后和指令结果运算，后续则一直操作这块空间就好
                if(!indexHasInstRes){
                    //存放地址结果,此时偏移重置，
                    VirtualRegister res=new VirtualRegister(function.getVirRegister(),this);
                    //更新当前存放gep指令结果的虚拟寄存器
                    setVirtualRegister(res);
                    storeAddressRegister.setValue(null);
                    //得到gep指令的基址所用的物理寄存器的基址，基址其实要么基于局部数组，要么基于标识符，要么基于参数提供的地址
                    //基于标识符的第一次可以直接获取寄存器，基于局部数组和参数第一次也可以直接获取寄存器
                    MachineInstruction inst=new MachineInstruction(block,res,AsmOpcode.add,AsmGenerate.pool.get(Register.zero),storeAddressRegister);
                    if(preInstruction!=null){
                        preInstruction.setNextInstruction(inst);
                    }
                    else{
                        block.setFirstInstruction(inst);
                    }
                    preInstruction=inst;
                    //加上基址的偏移
                    Imm imm=ImmPool.getImm(storeAddressRegister.stackPosition);
                    if(Tool.immCanUse(Opcode.Add,imm)){
                        res.setStackPosition(storeAddressRegister.stackPosition);
                    }
                    else{
                        //将立即数的值加载到临时寄存器
                        MachineInstruction loadImm=new MachineInstruction(block,null,AsmOpcode.li,t6,imm);
                        //然后再用加法将偏移和基址的地址相加
                        MachineInstruction step2=new MachineInstruction(block,res,AsmOpcode.add,res,t6);
                        preInstruction.setNextInstruction(loadImm);
                        loadImm.setNextInstruction(step2);
                        preInstruction=step2;
                    }
                    indexHasInstRes=true;
                    storeAddressRegister=res;
                }
                //将当前维度索引对应的一个分组大小加载到临时寄存器
                MachineInstruction getIndexGroupSize=new MachineInstruction(block,null,AsmOpcode.li,t6,ImmPool.getImm(indexType instanceof ArrayType arrayType?arrayType.getSmallestElementSize()*4:4));
                //计算偏移
                MachineInstruction getOffset=new MachineInstruction(block,t6,AsmOpcode.mulw,t6,offset);
                //增加偏移
                MachineInstruction addOffset=new MachineInstruction(block,storeAddressRegister,AsmOpcode.add,storeAddressRegister,t6);
                preInstruction.setNextInstruction(getIndexGroupSize);
                getIndexGroupSize.setNextInstruction(getOffset);
                getOffset.setNextInstruction(addOffset);
                preInstruction=addOffset;
            }
            if(indexType instanceof ArrayType arrayType){
                indexType=arrayType.getContainedType();
            }
        }
        setVirtualRegister(storeAddressRegister);
        return preInstruction;
    }

    @Override
    public int getDataSize() {
        return 8;
    }

    @Override
    public String printInform() {
        Value value=getOperand(0);
        StringBuilder stringBuilder=new StringBuilder("%"+getName());
        stringBuilder.append(" = ").append(Opcode.getOperate(getOpcode())).append(" ").append(sourceType.printInform()).append(", ").append(getType().printInform()).append(" %").append(value.getName());
        for(int i=1;i<numberUseOperate;i++){
            if(i==1)
                stringBuilder.append(", ");
            value=getOperand(i);
            stringBuilder.append(value.getType().printInform());
            stringBuilder.append(" ");
            if(value instanceof Instruction)
                stringBuilder.append("%").append(value.getName());
            else
                stringBuilder.append(value.printInform());
            if(i!=numberUseOperate-1)
                stringBuilder.append(", ");
        }
        return stringBuilder.toString();
    }
}
