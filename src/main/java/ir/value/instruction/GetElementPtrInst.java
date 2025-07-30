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
        //内容是提供的地址空间的基址
        VirtualRegister storeAddressRegister;
        //可能是一个全局标识符标签
        if(address instanceof GlobalVariable getGlobalVariable){
            storeAddressRegister=new VirtualRegister(function.getVirRegister(),0,address);
            preInstruction=asm.Tool.loadGlobalAddress(block,getGlobalVariable,storeAddressRegister,preInstruction);
        }
        //否则可能是alloc分配的地址空间的基址，或者另外一条gep指令的结果
        else{
            //获取alloc分配空间的基址，偏移量为0，新建是为了防止修改原来alloc分配的地址的基址，会序会根据
            storeAddressRegister=new VirtualRegister(function.getVirRegister(),0,address.getVirtualRegister(),0,address);
        }
        int offset=0;
        //当前索引对应的数组维度的子元素类型
        LLVMType indexType=sourceType instanceof ArrayType arrayType?arrayType.getContainedType():sourceType;
        //索引要么是一个整数立即数，要么是一条指令的计算结果
        for(int i=1;i<numberUseOperate;i++){
            Value indexV=getOperand(i);
            //索引
            int index=0;
            if(indexV instanceof ConstantInt constantInt){
                index=constantInt.getValue();
                if(indexType instanceof ArrayType arrayType){
                    offset+=arrayType.getSmallestElementSize()*index;
                    indexType=arrayType.getContainedType();
                }
                else{
                    offset+=index*4;
                }
            }
            //否则是ssa值或者一条指令的结果
            else{
                //获取结果值
                Operand operand=asm.Tool.getOperand(function,indexV);
                MachineInstruction updateAddress=new MachineInstruction(block,storeAddressRegister,AsmOpcode.add,storeAddressRegister,operand);
                if(preInstruction!=null)
                    preInstruction.setNextInstruction(updateAddress);
                else
                    block.setFirstInstruction(updateAddress);
                preInstruction=updateAddress;
            }
            if(indexType instanceof ArrayType arrayType){
                indexType=arrayType.getContainedType();
            }
        }
        if(offset!=0){
            preInstruction= Tool.getI64AddInstruction(function,block,preInstruction,storeAddressRegister,storeAddressRegister,ImmPool.getImm(offset));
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
