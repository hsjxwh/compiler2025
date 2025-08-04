package asm;

import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.identity.Compare;
import ir.identity.Opcode;
import ir.type.ArrayType;
import ir.type.IntegerType;
import ir.type.LLVMType;
import ir.type.PointerType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.Constant;
import ir.value.constant.GlobalVariable;
import ir.value.function.Argument;
import ir.value.function.Function;
import ir.value.instruction.GetElementPtrInst;

//汇编工具类
public class Tool {
    //某个调用的函数的浮点参数的个数和整型参数的个数
    public static int fRegisterNum=0;
    public static int iRegisterNum=0;
    //获取寄存器类型
    public static int getRegisterType(LLVMType type){
        if(type instanceof PointerType pointerType)
            type=pointerType.getPointType();
        if(type instanceof ArrayType||type.isInteger())
            return 0;
        else
            return 1;
    }

    //获取函数标签
    public static Label getFuncLabel(Function func){
        Label l=func.getLabel();
        if(l==null){
            l=new Label(func.getName());
            func.setLabel(l);
        }
        return l;
    }

    //获取全局标识符的标签
    public static Label getGlobalVLabel(GlobalVariable globalVariable){
        Label label=globalVariable.getLabel();
        if(label==null){
            label=new Label(globalVariable.getName());
            globalVariable.setLabel(label);
        }
        return label;
    }

    //获取块的标签
    public static Label getBlockVLabel(BasicBlock block){
        Label label=block.getLabel();
        if(label==null){
            label=new Label(".L"+block.getName()+"_"+block.getParent().getName());
            block.setLabel(label);
        }
        return label;
    }

    //从全局单值标识符加载值，opcode不是flw就是lw
    public static MachineInstruction loadGlobalV(MachineFunction function,MachineBasicBlock block,GlobalVariable globalVariable,VirtualRegister register,MachineInstruction preInstruction,int type){
        //获取全局标识符的标签
        Label label=Tool.getGlobalVLabel(globalVariable);
        //获取标签地址，存放在storeLabelAddress
        MachineInstruction storeLabelAddressToRegister=null;
        //将storeLabelAddress对应地址+0偏移的值加载到register的指令
        MachineInstruction storeArg;
        //存放标签地址的寄存器
        VirtualRegister storeLabelAddress;
        //有存放过标签地址就取，没有的话创建指令取
        if(globalVariable.getVirtualRegister()==null){
            storeLabelAddress=new VirtualRegister(function.getVirRegister(),0,globalVariable);
            globalVariable.setVirtualRegister(storeLabelAddress);
            storeLabelAddressToRegister=new MachineInstruction(block,null,AsmOpcode.la,storeLabelAddress,label);
            //更新指令
            if(preInstruction!=null){
                preInstruction.setNextInstruction(storeLabelAddressToRegister);
            }
            else
                block.setFirstInstruction(storeLabelAddressToRegister);
            preInstruction=storeLabelAddressToRegister;
        }
        else{
            storeLabelAddress=globalVariable.getVirtualRegister();
        }
        //如果目标空间不是栈空间的话，就可以直接将storeLabelAddress的值放到目标寄存器,但是再这之前需要保存就目标寄存器的值，如果不在使用的话第二阶段会移除指令
        if(register.physicRegister.id!=Register.s0){
            storeArg=new MachineInstruction(block,null,type==0?AsmOpcode.lw:AsmOpcode.flw,register,storeLabelAddress);
            storeArg.isSavingARegister=true;
        }
        //否则需要先用寄存器取值，再存放到栈空间
        else{
            PhysicRegister t6=AsmGenerate.pool.get(Register.t6);
            //获取值放到临时寄存器t6
            MachineInstruction getV=new MachineInstruction(block,null,type==0?AsmOpcode.lw:AsmOpcode.flw,t6,storeLabelAddress);
            //更新指令流
            if(preInstruction!=null){
                preInstruction.setNextInstruction(getV);
            }
            else
                block.setFirstInstruction(getV);
            //然后将值放到目标空间
            storeArg=new MachineInstruction(block,null,type==0?AsmOpcode.sw:AsmOpcode.fsw,t6,register);
            storeArg.argUsingStack=true;
            getV.setNextInstruction(storeArg);
            preInstruction=getV;
        }
        if(preInstruction!=null){
            preInstruction.setNextInstruction(storeArg);
        }
        else
            block.setFirstInstruction(storeArg);
        return storeArg;
    }

    //得到gep指令基址的物理寄存器id
    public int getPhysicRegisterId(VirtualRegister register){
        if(register.physicRegister!=null){
            return register.physicRegister.id;
        }
        else if(register.getRegister()!=null){
            return getPhysicRegisterId(register.getRegister());
        }
        else
            throw new IllegalArgumentException("gep的基址应该基于fp或者某个物理寄存器");
    }


    //从全局标识符加地址
    public static MachineInstruction loadGlobalAddress(MachineBasicBlock block,GlobalVariable globalVariable,VirtualRegister register,MachineInstruction preInstruction){
        MachineInstruction storeLabelAddressToRegister;
        if(globalVariable.getVirtualRegister()==null){
            //获取全局标识符的标签
            Label label=Tool.getGlobalVLabel(globalVariable);
            //获取标签地址，存放在register
            storeLabelAddressToRegister=new MachineInstruction(block,null,AsmOpcode.la,register,label);
            globalVariable.setVirtualRegister(register);
        }
        else{
            return null;
        }
        if(preInstruction!=null){
            preInstruction.setNextInstruction(storeLabelAddressToRegister);
        }
        else {
            block.setFirstInstruction(storeLabelAddressToRegister);
        }
        return storeLabelAddressToRegister;
    }

    //获取操作数
    public static Operand getOperand(MachineFunction function,Value value){
        Operand operand;
        if(value instanceof Constant constant){
            if(constant.getVirtualRegister()!=null)
                operand= constant.getVirtualRegister();
            else
                operand=ImmPool.getImm(constant);
        }
        else{
            //后续分配寄存器的时候需要根据是寄存器还是分配到栈空间选择插入将栈空间中的数据加载到实际寄存器的指令，因为计算要么用的是立即数，要么用的是寄存器，栈空间只起到存储的作用
            operand= value.getVirtualRegister();
            if(operand==null){
                throw new IllegalArgumentException("当前编译器中操作数只能是立即数或者某条指令的结果的结果，如果为null说明有指令的asmGenerate方法没写好");
            }
//            operand=new VirtualRegister(function.getVirRegister(),getRegisterType(value.getType()),null);
        }
        return operand;
    }

    //更新指令顺序
    public static void updateInstructionRel(MachineBasicBlock block,MachineInstruction preInstruction,MachineInstruction getLabelAddress,MachineInstruction load){
        if(preInstruction==null){
            block.setFirstInstruction(getLabelAddress);
            getLabelAddress.setNextInstruction(load);
        }
        else{
            preInstruction.setNextInstruction(getLabelAddress);
            getLabelAddress.setNextInstruction(load);
        }
    }

    //获取一块栈空间或者一个整数参数寄存器
    public static void getArgIVirtualRegister(VirtualRegister register,Value value){
        register.setType(0);
        register.value=value;
        if(iRegisterNum<8){
            register.setPhysicRegister(AsmGenerate.pool.get(Register.a0+iRegisterNum++));
        }
        else{
            //统一分配8字节空间，方便被调用函数在他的函数中基于fp+偏移取得战术的栈空间基址
            register.setPhysicRegister(AsmGenerate.pool.get(Register.s0));
            register.stackPosition=8;
        }
    }

    //获取一块栈空间或者一个浮点参数寄存器,只存单精度浮点数字，因此用4字空间
    public static void getArgFVirtualRegister(VirtualRegister register,Value value){
        register.setType(1);
        register.value=value;
        if(fRegisterNum<8){
            register.setPhysicRegister(AsmGenerate.pool.get(Register.fa0+fRegisterNum++));
        }
        else{
            //统一分配8字节空间，方便被调用函数在他的函数中基于fp+偏移取得战术的栈空间基址
            register.setPhysicRegister(AsmGenerate.pool.get(Register.s0));
            register.stackPosition=8;
        }
    }

    //获取参数存储的寄存器位置,插入保存寄存器原来的值的指令,后续需要判断sw指令的第一个操作数的寄存器是否有使用者，没有的话需要是你出保存参数寄存器原来的值的指令
    public static MachineInstruction getArgRegister(MachineFunction function, MachineBasicBlock block, Value value, MachineInstruction preInstruction){
        //存储地址的指令
        MachineInstruction storeArg;
        //存储结果的地方
        VirtualRegister register;
        //是全局标识符的时候一定是单值全局标识符,如果参数使用的是栈空间，需要再第一条指令调整偏移量
        if(value instanceof GlobalVariable globalVariable){
            int type=globalVariable.getValueType() instanceof IntegerType?0:1;
            register=new VirtualRegister(function.getVirRegister(),type,null,value);
            if(type==0){
                getArgIVirtualRegister(register,value);
            }
            else{
                getArgFVirtualRegister(register,value);
            }
            return loadGlobalV(function,block,globalVariable,register,preInstruction,type);
        }
        //gep指令的时候代表索取的是一个数组的地址,gep指令一定先于使用的使用的时候解析，因此直接获取虚拟寄存器即可,如果是数组的具体值会是一个load指令获取gep指令指向的值
        else if(value instanceof GetElementPtrInst){
            register=new VirtualRegister(function.getVirRegister(),0,null,value);
            getArgIVirtualRegister(register,value);
            //获取地址
            //地址可能存在一块栈空间，也右可能存在寄存器里面，默认存在寄存器里面，第二阶段分配了寄存器的时候，会自动根据是否是栈空间来插入读取指令并将操作数替换成寄存器
            //如果参数用栈空间那么用sd指令，否则用mv指令
            if(useSpaceIsStackSpace(register)){
                storeArg=new MachineInstruction(block,null,AsmOpcode.sd,value.getVirtualRegister(),register);
                storeArg.argUsingStack=true;
            }
            else{
                storeArg=new MachineInstruction(block,null,AsmOpcode.mv,register,value.getVirtualRegister());
                storeArg.isSavingARegister=true;
            }
        }
        //获取值
        else{
            int registerType;
            //参数是整型值
            if(getRegisterType(value.getType())==0) {
                registerType=0;
                register=new VirtualRegister(function.getVirRegister(),registerType,null,value);
                getArgIVirtualRegister(register,value);
            }
            //参数是浮点值
            else {
                registerType=1;
                register=new VirtualRegister(function.getVirRegister(),registerType,null,value);
                getArgFVirtualRegister(register,value);
            }
            //参数可能是一个立即数实参，也可能是一条指令的结果,默认它放在寄存器中，第二阶段会检查并根据需要插入指令
            Operand operand=getOperand(function,value);
            PhysicRegister t6=AsmGenerate.pool.get(Register.t6);
            if(operand instanceof Imm imm) {
                if(imm.constant!=null&&imm.constant.getVirtualRegister()!=null){
                    if (useSpaceIsStackSpace(register)) {
                        storeArg=new MachineInstruction(block,null,registerType==0?AsmOpcode.sw:AsmOpcode.fsw,imm.constant.getVirtualRegister(),register);
                    }
                    else {
                        storeArg=new MachineInstruction(block,null,registerType==0?AsmOpcode.mv:AsmOpcode.fmv_s_x,register,imm.constant.getVirtualRegister());
                    }
                }
                else{
                    MachineInstruction loadImm=new MachineInstruction(block,null,AsmOpcode.li,AsmGenerate.pool.get(Register.t6),imm);
                    if (useSpaceIsStackSpace(register)) {
                        storeArg=new MachineInstruction(block,null,registerType==0?AsmOpcode.sw:AsmOpcode.fsw,t6,register);
                    }
                    else {
                        storeArg=new MachineInstruction(block,null,registerType==0?AsmOpcode.mv:AsmOpcode.fmv_s_x,register,t6);
                    }
                    if(preInstruction!=null){
                        preInstruction.setNextInstruction(loadImm);
                    }
                    else
                        block.setFirstInstruction(loadImm);
                    loadImm.setNextInstruction(storeArg);
                    preInstruction=loadImm;
                }
            }
            else{
                if(useSpaceIsStackSpace(register)){
                   storeArg=new MachineInstruction(block,null,registerType==0?AsmOpcode.sw:AsmOpcode.fsw,operand,register);
                   storeArg.argUsingStack=true;
                }
                else{
                    storeArg=new MachineInstruction(block,null,registerType==0?AsmOpcode.mv:AsmOpcode.fmv_s,register,value.getVirtualRegister());
                    storeArg.isSavingARegister=true;
                }
            }
        }
        if(preInstruction!=null)
            preInstruction.setNextInstruction(storeArg);
        else
            block.setFirstInstruction(storeArg);
        return storeArg;
    }

    //判断当前虚拟寄存器使用的空间是栈空间还是寄存器空间
    public static boolean useSpaceIsStackSpace(VirtualRegister register){
        if(register.physicRegister!=null&&Register.isStack(register.getPhysicRegister().id))
            return true;
        if(register.getRegister()!=null){
            VirtualRegister temp=register.getRegister();
            while(temp.getRegister()!=null){
                temp=temp.getRegister();
            }
            return Register.isStack(temp.getPhysicRegister().id);
        }
        return false;
    }

    //整数立即数是否可以直接计算
    public static boolean immCanUse(int opcode,Imm imm){
        return switch (opcode){
            case Opcode.Add-> imm.iValue>=-2048&&imm.iValue<=2047;
            case Opcode.Sub->-imm.iValue>=-2048&&-imm.iValue<=2047;
            case Opcode.Shl,Opcode.LShr,Opcode.AShr-> imm.iValue>=0&&imm.iValue<=31;
            default -> false;
        };
    }

    //有可能遇到往phinode来源插入指令的时候，来源块还没遍历到的情况，此时需要把值搞进去
    public static void modifyVirtualRegister(Operand operand){
        if(operand instanceof VirtualRegister virtualRegister){
            Value value=virtualRegister.value;
            if(value!=null&&value.getVirtualRegister()!=null&&virtualRegister.physicRegister==null&&virtualRegister.getRegister()==null){
                VirtualRegister source=value.getVirtualRegister();
                virtualRegister.stackPosition=source.stackPosition;
                virtualRegister.physicRegister=source.getPhysicRegister();
                virtualRegister.setRegister(virtualRegister.getRegister());
            }
        }
    }

    //判断当前指令的操作数是否需要分配寄存器或者分配栈空间
    //一下情况不需要抢夺：(1)操作数是立即数
    //                 （2）操作数已经是一个物理寄存器
    //                 （3）操作数是一个虚拟寄存器，但是其内部已经分配了物理寄存器
    //                  (4)操作数是一个虚拟寄存器，其内部虚拟寄存器对象不为空，因为在当前代码中虚拟寄存器中包含虚拟寄存器的代表虚拟寄存器的地址取其虚拟寄存器成员指向的地址加上0偏移
    public static boolean ifNeedRegisterOrStackSpace(Operand operand){
        if(operand instanceof Imm)
            return false;
        if(operand instanceof PhysicRegister)
            return false;
        if(operand instanceof Label)
            return false;
        if(operand instanceof VirtualRegister virtualRegister){
            return virtualRegister.physicRegister == null && virtualRegister.getRegister() == null;
        }
        return true;
    }

    //根据位置获取use对象
    public static Use getUse(MachineInstruction inst,int position){
        //修改指令的信息，因为他的结果只能是寄存器类型，操作数能是立即数和寄存器，但是都不能是栈空间
        return switch (position){
            case Distribute.ValueNeedSpace.operand1 -> inst.operand1;
            case Distribute.ValueNeedSpace.operand2 -> inst.operand2;
            case Distribute.ValueNeedSpace.res -> inst.res;
            default -> throw new RuntimeException("更改指令操作数的时候，位置错误");
        };
    }

    //当virtualRegister更新的时候，更新指令的数据，更新虚拟寄存器的使用者链
    public static VirtualRegister checkUpdateVirtualRegister(MachineInstruction instruction,VirtualRegister virtualRegister,int position){
        if(virtualRegister.value==null)
            return virtualRegister;
        if(virtualRegister.value.getVirtualRegister()!=null&&virtualRegister.value.getVirtualRegister()!=virtualRegister){
            instruction.changeData(virtualRegister.value.getVirtualRegister(),Tool.getUse(instruction,position),position);
            virtualRegister=virtualRegister.value.getVirtualRegister();
        }
        return virtualRegister;
    }

    //将立即数加载到寄存器
    public static MachineInstruction loadImmToRegister(MachineFunction function,MachineBasicBlock block,Imm imm,VirtualRegister register,MachineInstruction preInstruction,boolean useTmpRegister){
        MachineInstruction loadImm;
        register.useTmpRegister=useTmpRegister;
        //如果是浮点寄存器，那吗立即数需要先加载到整数寄存器当中，再加入到浮点寄存器当中
        if(register.getType()==1){
            //存放浮点立即数的整数寄存器
            VirtualRegister storeFImmIRegister=new VirtualRegister(function.getVirRegister(),0,imm.getConstant());
            storeFImmIRegister.useTmpRegister=true;
            //将浮点数存放到整数寄存器当中
            MachineInstruction loadFImmToIRegister=new MachineInstruction(block,null,AsmOpcode.li,storeFImmIRegister,imm);
            if(preInstruction!=null){
                preInstruction.setNextInstruction(loadFImmToIRegister);
            }
            else{
                block.setFirstInstruction(loadFImmToIRegister);
            }
            preInstruction=loadFImmToIRegister;
            //将整数寄存器当中的值存入到目标浮点寄存器当中的类型当中
            loadImm=new MachineInstruction(block,null,AsmOpcode.fmv_s_x,register,storeFImmIRegister);
        }
        else{
            loadImm=new MachineInstruction(block,null,AsmOpcode.li,register,imm);
        }
        if(!register.useTmpRegister){
            if(imm.constant!=null){
                imm.constant.setVirtualRegister(register);
            }
        }
        if(preInstruction!=null){
            preInstruction.setNextInstruction(loadImm);
        }
        else{
            block.setFirstInstruction(loadImm);
        }
        return loadImm;
    }

    //将立即数加载到寄存器,并将指令插入到instruction前方,在phinode节点使用
    public static MachineInstruction loadImmToRegisterForPhi(MachineBasicBlock sourceBlock,MachineFunction function,Imm imm,VirtualRegister register,MachineInstruction nextInstruction){
        MachineInstruction loadImm;
        //如果是浮点寄存器，那吗立即数需要先加载到整数寄存器当中，再加入到浮点寄存器当中
        if(register.getType()==1){
            //存放浮点立即数的整数寄存器
            VirtualRegister storeFImmIRegister=new VirtualRegister(function.getVirRegister(),0,imm.getConstant());
            //将浮点数存放到整数寄存器当中
            MachineInstruction loadFImmToIRegister=new MachineInstruction(sourceBlock,null,AsmOpcode.li,storeFImmIRegister,imm);
            insertBeforeJump(sourceBlock,nextInstruction,loadFImmToIRegister);
            //将整数寄存器当中的值存入到目标浮点寄存器当中的类型当中
            loadImm=new MachineInstruction(sourceBlock,null,AsmOpcode.fmv_s_x,register,storeFImmIRegister);
            loadFImmToIRegister.setNextInstruction(loadImm);
        }
        else{
            loadImm=new MachineInstruction(sourceBlock,null,AsmOpcode.li,register,imm);
        }
        return loadImm;
    }

    //当运行到跳转指令或者返回指令的时候，可能遇到结束指令不为空的情况，此时事因为有phi节点插入了，此时只需要将它们插入到当前指令前面就像
    public static void makePhiBeforeJump(MachineBasicBlock block, MachineInstruction instruction){
        MachineInstruction phiFirst=block.getEndInstruction();
        //得到第一条phi节点
        while(phiFirst.preInstruction!=null){
            phiFirst=phiFirst.preInstruction;
        }
        if(instruction.preInstruction!=null){
            instruction.preInstruction.nextInstruction=phiFirst;
            phiFirst.preInstruction=instruction.preInstruction;
        }
        else{
            block.setFirstInstruction(phiFirst);
        }
        //只有一条指令
        if(phiFirst==block.getEndInstruction()){
            phiFirst.nextInstruction=instruction;
            instruction.preInstruction=phiFirst;
        }
        //有一群指令
        else{
            MachineInstruction end=block.getEndInstruction();
            instruction.preInstruction=end;
            end.nextInstruction=instruction;
        }
        block.setEndInstruction(null);
    }

    //在跳转指令前插入指令
    public static void insertBeforeJump(MachineBasicBlock block,MachineInstruction des,MachineInstruction instruction){
        //最远的
        MachineInstruction farJump=null;
        while(des!=null&&AsmOpcode.isJump(des.opcode)){
            farJump=des;
            des=des.preInstruction;
        }
        if(farJump==null){
            if(des!=null){
                des.insertNextInstruction(instruction);
                block.setEndInstruction(instruction);
            }
            else{
                block.setEndInstruction(instruction);
            }
        }
        else{
            farJump.insertPreInstruction(instruction);
        }
    }

    //获取一个元素的大小
    public static int getDataSize(VirtualRegister virtualRegister){
        if(virtualRegister.value!=null){
            return virtualRegister.value.getDataSize();
        }
        else{
            return getDataSize(virtualRegister.getRegister());
        }
    }

    //获取优先系数，没有值的为0即可
    public static int getOptimizationScore(VirtualRegister virtualRegister){
        if(virtualRegister.value!=null){
            return virtualRegister.value.getOptimizationScore();
        }
        else if(virtualRegister.getRegister()!=null){
            return getOptimizationScore(virtualRegister.getRegister());
        }
        else
            return 0;
    }
    //获取寄存器的名字
    public static String getRegisterName(Operand operand){
        if(operand instanceof PhysicRegister physicRegister){
            return Register.getName(physicRegister.id);
        }
        else if(operand instanceof VirtualRegister virtualRegister){
            if(virtualRegister.physicRegister!=null)
                return Register.getName(virtualRegister.physicRegister.id);
            else
                return Tool.getRegisterName(virtualRegister.getRegister());
        }
        else{
            throw new IllegalArgumentException("当前获取的寄存器名称对象是立即数不是寄存器");
        }
    }

    //获取寄存器的编号
    public static int getRegisterId(Operand operand){
        if(operand instanceof PhysicRegister physicRegister){
            return physicRegister.id;
        }
        else{
            return getRegisterId(((VirtualRegister)operand).getRegister());
        }
    }

    //获取操作数包含一个立即数的整数指令
    public static MachineInstruction getIBinaryInstructionHasImm(MachineFunction function,MachineBasicBlock block,MachineInstruction preInstruction,Operand res,Operand operand1,Operand operand2,int opcode){
        MachineInstruction instruction;
        int immPosition=operand1 instanceof Imm?0:1;
        Imm imm=immPosition==0?(Imm) operand1:(Imm) operand2;
        //当指令是加法或者与、或、异或的时候不用遵循第二个操作数是立即数的规则，因为可以互换位置
        //加减法立即数超过12位则不能再使用寄存器与立即数交互的指令
        if(immPosition==1&&immCanUse(opcode,imm)||immCanUse(opcode,imm)&&(Opcode.Add==opcode||opcode==Opcode.And||opcode==Opcode.Or||opcode==Opcode.Xor)){
            instruction=getIBinaryInstructionForOneRegister(block,res,immPosition==0?operand2:operand1,imm,opcode);
            if(preInstruction!=null){
                preInstruction.setNextInstruction(instruction);
            }
            else{
                block.setFirstInstruction(instruction);
            }
        }
        else{
            //存放立即数的虚拟寄存器
            VirtualRegister storeImm;
            if(imm.constant!=null&&imm.constant.getVirtualRegister()!=null){
                storeImm=imm.constant.getVirtualRegister();
            }
            else{
                storeImm=new VirtualRegister(function.getVirRegister(),0,imm.getConstant());
                //将立即数存到虚拟寄存器，并更新指令流
                MachineInstruction loadImm=loadImmToRegister(function,block,imm,storeImm,preInstruction,true);
                if(preInstruction!=null){
                    preInstruction.setNextInstruction(loadImm);
                }
                else{
                    block.setFirstInstruction(loadImm);
                }
                preInstruction=loadImm;
            }
            //创建指令，什么位置是立即数，那么对应操作数的位置填写存放立即数的虚拟寄存器storeImm
            instruction=getIBinaryInstructionForAllRegister(block,res,immPosition==0?storeImm:operand1,immPosition==1?storeImm:operand2,opcode);
            if(preInstruction!=null){
                preInstruction.setNextInstruction(instruction);
            }
            else{
                block.setFirstInstruction(instruction);
            }
        }
        return instruction;
    }

    //创建一条二元指令，其中两个操作数都是寄存器
    public static MachineInstruction getIBinaryInstructionForAllRegister(MachineBasicBlock block,Operand res,Operand operand1,Operand operand2,int opcode){
        return switch (opcode){
            case Opcode.Add->new MachineInstruction(block,res,AsmOpcode.addw, operand1, operand2);
            case Opcode.Sub -> new MachineInstruction(block,res,AsmOpcode.subw, operand1, operand2);
            case Opcode.Mul -> new MachineInstruction(block,res,AsmOpcode.mulw, operand1, operand2);
            case Opcode.Div -> new MachineInstruction(block,res,AsmOpcode.divw, operand1, operand2);
            case Opcode.Rem -> new MachineInstruction(block,res,AsmOpcode.remw, operand1, operand2);
            case Opcode.And -> new MachineInstruction(block,res,AsmOpcode.and, operand1, operand2);
            case Opcode.Or -> new MachineInstruction(block,res,AsmOpcode.or, operand1, operand2);
            case Opcode.Xor -> new MachineInstruction(block,res,AsmOpcode.xor, operand1, operand2);
            case Opcode.Shl -> new MachineInstruction(block,res,AsmOpcode.sllw, operand1, operand2);
            case Opcode.LShr -> new MachineInstruction(block,res,AsmOpcode.srlw, operand1, operand2);
            case Opcode.AShr -> new MachineInstruction(block,res,AsmOpcode.sraw, operand1, operand2);
            default -> throw new IllegalArgumentException("当前方法getIBinaryInstructionHasImm不支持操作码"+opcode);
        };
    }

    //创建一条二元指令，其中第一个操作数是寄存器，第二个是整数立即数
    public static MachineInstruction getIBinaryInstructionForOneRegister(MachineBasicBlock block,Operand res,Operand operand,Imm imm,int opcode){
        return switch (opcode){
            case Opcode.Add->new MachineInstruction(block,res,AsmOpcode.addiw,operand,imm);
            case Opcode.Sub -> new MachineInstruction(block,res,AsmOpcode.addiw,operand,ImmPool.getImm(-imm.iValue));
            case Opcode.Shl->new MachineInstruction(block,res,AsmOpcode.slliw,operand,imm);
            case Opcode.LShr->new MachineInstruction(block,res,AsmOpcode.srliw,operand,imm);
            case Opcode.AShr->new MachineInstruction(block,res,AsmOpcode.sraiw,operand,imm);
            default -> throw new IllegalArgumentException("立即数指令中不含操作码"+opcode);
        };
    }

    //获取一条二元操作浮点数指令的汇编指令类
    public static MachineInstruction getFBinaryInstruction(MachineFunction function,MachineBasicBlock block,MachineInstruction preInstruction,Operand res,Operand operand1,Operand operand2,int opcode){
        VirtualRegister storeImmPosition0=null;
        MachineInstruction storeImmPosition0ToRegister;
        VirtualRegister storeImmPosition1=null;
        MachineInstruction storeImmPosition1ToRegister;
        if(operand1 instanceof Imm imm){
            if(imm.constant!=null&&imm.constant.getVirtualRegister()!=null){
                storeImmPosition0=imm.constant.getVirtualRegister();
            }
            else{
                storeImmPosition0=new VirtualRegister(function.getVirRegister(),1,imm.getConstant());
                storeImmPosition0ToRegister=loadImmToRegister(function,block,imm,storeImmPosition0,preInstruction,true);
                preInstruction=storeImmPosition0ToRegister;
            }
        }
        if(operand2 instanceof Imm imm){
            if(imm.constant!=null&&imm.constant.getVirtualRegister()!=null){
                storeImmPosition1=imm.constant.getVirtualRegister();
            }
            else{
                storeImmPosition1=new VirtualRegister(function.getVirRegister(),1,imm.getConstant());
                storeImmPosition1ToRegister=loadImmToRegister(function,block,imm,storeImmPosition1,preInstruction,true);
                preInstruction=storeImmPosition1ToRegister;
            }
        }
        MachineInstruction instruction;
        if(storeImmPosition0!=null){
            instruction=getFBinaryInstructionForAllRegister(block,res,storeImmPosition0,operand2,opcode);
        }
        else if(storeImmPosition1!=null){
            instruction=getFBinaryInstructionForAllRegister(block,res,operand1,storeImmPosition1,opcode);
        }
        else{
            instruction=getFBinaryInstructionForAllRegister(block,res,operand1,operand2,opcode);
        }
        if(preInstruction!=null){
            preInstruction.setNextInstruction(instruction);
        }
        else if(block.firstInstruction==null){
            block.firstInstruction=instruction;
        }
        return instruction;
    }

    //获取两个操作数是寄存器的浮点运算指令
    public static MachineInstruction getFBinaryInstructionForAllRegister(MachineBasicBlock block,Operand res,Operand operand1,Operand operand2,int opcode){
        return switch (opcode){
            case Opcode.FAdd -> new MachineInstruction(block,res,AsmOpcode.fadd_s,operand1,operand2);
            case Opcode.FSub -> new MachineInstruction(block,res,AsmOpcode.fsub_s,operand1,operand2);
            case Opcode.FMUL -> new MachineInstruction(block,res,AsmOpcode.fmul_s,operand1,operand2);
            case Opcode.FDiv -> new MachineInstruction(block,res,AsmOpcode.fdiv_s,operand1,operand2);
            default -> throw new IllegalArgumentException("浮点指令没有操作码"+opcode);
        };
    }

    //获取一条二元操作整数指令的汇编指令类
    public static MachineInstruction getIBinaryInstruction(MachineFunction function,MachineBasicBlock block,MachineInstruction preInstruction,Operand res,Operand operand1,Operand operand2,int opcode){
        if(operand1 instanceof Imm||operand2 instanceof Imm){
            return getIBinaryInstructionHasImm(function,block,preInstruction,res,operand1,operand2,opcode);
        }
        else{
            MachineInstruction instruction=getIBinaryInstructionForAllRegister(block,res,operand1,operand2,opcode);
            if(preInstruction!=null){
                preInstruction.setNextInstruction(instruction);
            }
            else{
                block.firstInstruction=instruction;
            }
            return instruction;
        }
    }

    //获取比较浮点数的指令
    public static MachineInstruction getFCmpInstruction(MachineBasicBlock block,Operand res,Operand operand1,Operand operand2,int subClassData){
        return switch (subClassData) {
            case Compare.FEQ, Compare.FNEQ -> new MachineInstruction(block, res, AsmOpcode.feq_s, operand1, operand2);
            case Compare.FSGT -> new MachineInstruction(block, res, AsmOpcode.flt_s, operand2, operand1);
            case Compare.FSGE -> new MachineInstruction(block, res, AsmOpcode.fle_s, operand2, operand1);
            case Compare.SLT -> new MachineInstruction(block, res, AsmOpcode.flt_s, operand1, operand2);
            case Compare.SLE -> new MachineInstruction(block, res, AsmOpcode.fle_s, operand1, operand2);
            default -> throw new IllegalArgumentException("没有这种浮点比较");
        };
    }

    //获取整数比较指令
    public static MachineInstruction getICmpInstruction(MachineBasicBlock block,Operand res,Operand register1,Operand register2,int subClassData){
        return switch (subClassData){
            case Compare.EQ,Compare.NEQ  ->new MachineInstruction(block,res, AsmOpcode.xor,register1,register2);
            case Compare.SLT -> new MachineInstruction(block,res,AsmOpcode.slt,register1,register2);
            case Compare.SLE -> new MachineInstruction(block,res,AsmOpcode.sle,register1,register2);
            case Compare.SGT -> new MachineInstruction(block,res,AsmOpcode.sgt,register1,register2);
            case Compare.SGE -> new MachineInstruction(block,res,AsmOpcode.sge,register1,register2);
            default -> throw new IllegalArgumentException("没有这种整数比较");
        };
    }
}
