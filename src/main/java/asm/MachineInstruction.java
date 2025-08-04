package asm;

import asm.identity.AsmOpcode;

//指令类，指令本身是一个user，因为它使用了操作数，即虚拟寄存器VirtualRegister
public class MachineInstruction extends Operand {
    MachineBasicBlock parent;
    //该指令处于当前块中的哪一条指令
    MachineInstruction preInstruction;
    MachineInstruction nextInstruction;
    //由于当前函数的参数揩油直接在第二阶段设置成正确的栈帧，此时needAdjustAtStep为false
    boolean needAdjustAtStep3=true;
    //如果当前函数的返回值不是phi节点的话，需要根据返回值是计算指令还是说是单值来选择调整指令
    //在第一阶段的时候如果不是立即数会默认使用将一个寄存器的值移动到另一条指令的位移指令
    //因此如果是栈空间需要转换指令
    boolean isReturnNoPhi=false;
    //指令类型
    int opcode;
    //指令结果的生命周期
    int life;
    Use res;
    Use operand1;
    Use operand2;
    int numOperands;
    //如果是传递函数实参的时候将原来存储在参数寄存器的值保存到栈空间中的指令，因此标记存志的指令，检测寄存器是否在使用，子啊使用则插入保存值的指令
    public boolean isSavingARegister=false;
    //如果调用函数时某个实参存再栈空间中，那么第一条使用它的指令需要调整偏移，argUsingStack为真的时候是第一条使用它的指令
    public boolean argUsingStack=false;
    //当前为防止phinode节点所用的寄存器的值在过程中被覆盖，因此统一采用栈空间（除了返回值）,然后遇到的第一条移动值到目标栈空间的指令需要调节偏移，其他不用，只要做到在遍历的时候做到第一次遇到的时候改数值就好了
    public boolean isPhiFirst =false;
    //如果当前指令是保存函数调用的返回结果的指令的话标志为真
    public boolean isSaveCall =false;
    //标记当前指令是否弃用
    public boolean drop=false;
    public MachineInstruction(MachineBasicBlock parent,Operand res,int opcode,Operand operand1,Operand operand2) {
        this.parent = parent;
        this.opcode = opcode;
        if(operand1!=null)
            this.operand1 = new Use(this,operand1);
        if(operand2!=null)
            this.operand2 = new Use(this,operand2);
        if(res!=null)
            this.res = new Use(this,res);
        updateUserList(operand1,this.operand1);
        updateUserList(operand2,this.operand2);
        updateUserList(res,this.res);
        numOperands=2;
    }

    public MachineInstruction(MachineBasicBlock parent,Operand res,int opcode,Operand operand1) {
        this.parent = parent;
        this.opcode = opcode;
        if(operand1!=null)
            this.operand1 = new Use(this,operand1);
        updateUserList(operand1,this.operand1);
        if(res!=null)
            this.res = new Use(this,res);
        updateUserList(res,this.res);
        numOperands=1;
    }

    public MachineInstruction(MachineBasicBlock parent,int opcode) {
        this.parent = parent;
        this.opcode = opcode;
        numOperands=0;
    }

    //仅再阶段1使用，当前节点后面一定没节点
    public void setNextInstruction(MachineInstruction nextInstruction) {
        this.nextInstruction = nextInstruction;
        if(nextInstruction!=null)
            nextInstruction.preInstruction=this;
    }

    //往前插入指令
    public void insertPreInstruction(MachineInstruction instruction) {
        instruction.nextInstruction=this;
        instruction.preInstruction=preInstruction;
        if(preInstruction!=null){
            preInstruction.setNextInstruction(instruction);
        }
        else{
            parent.setFirstInstruction(instruction);
        }
        this.preInstruction=instruction;
    }

    //往后插入指令
    public void insertNextInstruction(MachineInstruction instruction) {
        instruction.nextInstruction=nextInstruction;
        instruction.preInstruction=this;
        if(nextInstruction!=null){
            nextInstruction.setPreInstruction(instruction);
        }
        this.nextInstruction=instruction;
    }

    //更新操作数的使用者链
    public void updateUserList(Operand operand,Use use){
        if(use==null)
            return;
        operand.addUse(use);
    }

    public void setPreInstruction(MachineInstruction preInstruction) {
        this.preInstruction = preInstruction;
    }

    public int getOpcode() {
        return opcode;
    }

    public void setOpcode(int opcode) {
        this.opcode = opcode;
    }

    public MachineInstruction getPreInstruction() {
        return preInstruction;
    }

    public MachineInstruction getNextInstruction() {
        return nextInstruction;
    }

    //修改某个位置的数据
    public void changeData(VirtualRegister operand,Use use,int position){
        use.removeUserFromList();
        Use use1=new Use(this,operand);
        operand.addUse(use1);
        switch(position){
            case Distribute.ValueNeedSpace.res ->{
                res=use1;
            }
            case Distribute.ValueNeedSpace.operand1->{
                operand1=use1;
            }
            case Distribute.ValueNeedSpace.operand2->{
                operand2=use1;
            }
            default -> throw new IllegalArgumentException("汇编指令没有这个位置的数据可以修改");
        }
    }

    public boolean isNeedAdjustAtStep3() {
        return needAdjustAtStep3;
    }

    public void setNeedAdjustAtStep3(boolean needAdjustAtStep3) {
        this.needAdjustAtStep3 = needAdjustAtStep3;
    }


    //从指令链中移除某指令
    public void removeInstructionFromList(){
        if(preInstruction!=null)
            preInstruction.setNextInstruction(nextInstruction);
        if(nextInstruction!=null)
            nextInstruction.preInstruction=preInstruction;
    }

    public boolean isReturnNoPhi() {
        return isReturnNoPhi;
    }

    public void setReturnNoPhi(boolean returnNoPhi) {
        isReturnNoPhi = returnNoPhi;
    }

    public boolean isPhiFirst() {
        return isPhiFirst;
    }

    public void setPhiFirst(boolean phiFirst) {
        isPhiFirst = phiFirst;
    }

    public String printToFile() {
        StringBuilder stringBuilder=new StringBuilder();
        Operand operand1=this.operand1==null?null:this.operand1.operand;
        Operand operand2=this.operand2==null?null:this.operand2.operand;
        Operand res=this.res==null?null:this.res.operand;
        stringBuilder.append(AsmOpcode.getOperate(opcode)).append(" ");
        switch(opcode){
            //加载/存储运算,寄存器栈空间操作
            case AsmOpcode.sw,AsmOpcode.lw,AsmOpcode.sd,AsmOpcode.ld,AsmOpcode.fsw,AsmOpcode.flw,AsmOpcode.fld,AsmOpcode.fsd:
                stringBuilder.append(Tool.getRegisterName(operand1)).append(",");
                stringBuilder.append(((VirtualRegister) operand2).getOffsetAndBaseAdd());
                break;
            //有结果的寄存器寄存器操作
                //整数运算操作
            case AsmOpcode.add, AsmOpcode.addw, AsmOpcode.sub, AsmOpcode.subw, AsmOpcode.mulw, AsmOpcode.divw, AsmOpcode.remw, AsmOpcode.and, AsmOpcode.or, AsmOpcode.xor, AsmOpcode.sraw, AsmOpcode.srlw, AsmOpcode.sllw,
                 //浮点数运算操作
                 AsmOpcode.fadd_s, AsmOpcode.fsub_s, AsmOpcode.fmul_s, AsmOpcode.fdiv_s, AsmOpcode.fsgnjn_s,
                 //类型转换指令
                 AsmOpcode.fcvt_s_w, AsmOpcode.fcvt_w_s,
                 //整数比较
                 AsmOpcode.slt, AsmOpcode.sge, AsmOpcode.sgt,
                 //浮点比较
                 AsmOpcode.flt_s, AsmOpcode.fle_s, AsmOpcode.feq_s
                 :
                stringBuilder.append(Tool.getRegisterName(res)).append(",");
                stringBuilder.append(Tool.getRegisterName(operand1)).append(",");
                stringBuilder.append(Tool.getRegisterName(operand2));
                break;
            //整数寄存器立即数操作
            case AsmOpcode.addi,AsmOpcode.addiw,AsmOpcode.slliw,AsmOpcode.srliw,AsmOpcode.sraiw:
                stringBuilder.append(Tool.getRegisterName(res)).append(",");
                stringBuilder.append(Tool.getRegisterName(operand1)).append(",");
                stringBuilder.append(((Imm)operand2).iValue);
                break;
            //无结果(没有三个操作数的那种)的寄存器寄存器操作
                //浮点移动指令
            case AsmOpcode.fmv_s_x,AsmOpcode.fmv_s,
                 //整数移动
                 AsmOpcode.mv:
                stringBuilder.append(Tool.getRegisterName(operand1)).append(",");
                stringBuilder.append(Tool.getRegisterName(operand2));
                break;
            //函数调用
            case AsmOpcode.call,AsmOpcode.j:
                stringBuilder.append(((Label)operand1).name);
                break;
            case AsmOpcode.li:
                stringBuilder.append(Tool.getRegisterName(operand1)).append(",");
                stringBuilder.append(((Imm)operand2).iValue);
                break;
            //加载地址，无条件跳转，条件跳转
            case AsmOpcode.la,AsmOpcode.beqz,AsmOpcode.bnez:
                stringBuilder.append(Tool.getRegisterName(operand1)).append(",");
                stringBuilder.append(((Label)operand2).name);
                break;
            //函数返回
            case AsmOpcode.ret:
                break;
            default:
                throw new IllegalArgumentException("没有这个指令操作码"+opcode);
        }
        return stringBuilder.toString();
    }
}


