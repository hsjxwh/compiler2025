package asm;

import asm.identity.Register;
import ir.value.Value;
import ir.value.constant.Constant;

//虚拟寄存器类
public class VirtualRegister extends Operand {
    int id;
    //不知道具体物理寄存器的时候分配的虚拟寄存器，后续physicRegister就是register的physicRegister
    private VirtualRegister register=null;
    PhysicRegister physicRegister=null;
    //fp开始已经使用的空间
    public static int useSpace=0;
    //相对寄存器偏移，此时physicRegister应该为sp或者fp
    int stackPosition=0;
    //为0整型寄存器，为1浮点寄存器
    int type;
    //如果是加载立即数或者因为计算而把值加载到寄存器中的话，标志为真,意思是为真的话只是临时使用这个寄存器
    boolean useTmpRegister=false;
    //如果代表数组基址，则标志isAllocAddress为true，
    public boolean isAllocAddress=false;
    //如果是第一阶段生成的栈基址，大部分需要在第二阶段考虑对齐
    public boolean needAdjustAddress=false;
    //是否是当前函数的实参。如果是那么是需要不同的偏移计算方式的，因为当前局部分配的空间都是fp-偏移得到栈空间基址，
    // 但是如果是当前函数的实参的话，他的参数如果被分配到了栈空间，那么他应该在当前函数的调用者的栈帧当中，也就是说该用加法计算偏移，即fp+offset
    public boolean isArg =false;
    //需要注意的是寄存器被抢夺的时候并不会修改当前使用者链的关系，而是等遍历到把VirtualRegister当作操作数使用的指令对象的时候才会更新
    //因为过程中可能发生过很多次抢夺或者被抢夺的情况，避免因为实时修改而花费多些时间
    //当前虚拟寄存器的使用者链头,和ir的User不是一个类
    Use head=null;
    //当前虚拟寄存器的使用链尾
    Use tail=null;
    int stackBase=-1;
    int stackOffset=-1;
    public static StringBuilder stringBuilder;
    //虚拟寄存器需要增加一个value的成员是因为：
    // （1）在第二此扫描的时候才能确定具体的位置，可能存在寄存器，也可能存在栈空间当中，而在指令执行的过程中，也有可能遇到抢夺成功了别人的寄存器或者说寄存器被抢夺的情况，此时value的应该创建一个新的虚拟寄存器对象给value
    // 此时指令需要插入保存源数据到栈空间的指令和存储值到寄存器的指令
    //那么此时需要对于value对象中的寄存器对象，如果不是同一个就需要更新
    //(2)当alloc指令确定偏移量的时候需要修改所有以他为基址的gep指令和数组参数的地址
    Value value=null;
    public VirtualRegister(int id,int type,Value value){
        this.id=id;
        this.type=type;
        this.value=value;
    }

    public VirtualRegister(int id,Value value) {
        this.id = id;
        this.value=value;
    }

    public VirtualRegister(int id, int type, PhysicRegister physicRegister,Value value) {
        this.id=id;
        this.type=type;
        this.physicRegister=physicRegister;
        this.value=value;
    }

    //使用这条指令创建一个虚拟寄存器的话，所使用的寄存器一定是fp或者sp，用于使用栈空间
    public VirtualRegister(int id,int type,PhysicRegister physicRegister,int stackPosition,Value value) {
        this.id=id;
        this.type=type;
        this.physicRegister=physicRegister;
        this.stackPosition=stackPosition;
        this.value=value;
    }

    /*
        主要作用：
            （1）用lw/flw从用la指令获取的全局单值标识符标签地址中偏移为0的位置取出数据做函数的实参，register代表存储全局单值标识符标签地址的寄存器，this代表全局单值标识符标签地址中偏移为0的位置
                    其实就是相当于lw ?,0(register),其中0(register)是this，也就是说我们只需要分配空间给register就行
            （2）gep指令中设置基址是局部数组分配空间的基址加上偏移0的地址，register代表是局部数组分配空间的基址或者说另外一条gep指令指向的结果地址，this代表局部数组分配空间的基址加上偏移0的地址，
                    当是局部数组分配空间的基址的时候，alloc分配了栈空间就好，里面的register是基于fp指针的偏移
                    另外一个直接计算好正确的偏移存放好就行
            （3）load指令中等待取数据的地址，地址可能是数组（包括局部和全局）的某个位置，也可能是某个全局单值标识符的标签地址，
                    此时register指的是我们的操作数addr计算的结果地址，this代表register所指向的的指中偏移为0的位置
                    作用是用lw或者flw从目标地址中取出数据
            （4）store中数据即将被存放到的地址，地址可能是数组（包括局部和全局）的某个位置，也可能是某个全局单值标识符的标签地址，其余和（3）差不多
    */
    public VirtualRegister(int id,int type,VirtualRegister register,int stackPosition,Value value) {
        this.id=id;
        this.type=type;
        this.register=register;
        this.stackPosition=stackPosition;
        this.value=value;
    }

    public static void init(){
        //因为帧指针指向保存的旧帧指针，因此一开始旧使用了8个字节
        useSpace=-8;
    }

    public PhysicRegister getPhysicRegister() {
        return physicRegister;
    }

    public void setPhysicRegister(PhysicRegister physicRegister) {
        this.physicRegister = physicRegister;
    }

    public int getStackPosition() {
        return stackPosition;
    }

    public void setStackPosition(int stackPosition) {
        this.stackPosition = stackPosition;
    }

    public static int getUseSpace() {
        return useSpace;
    }

    public static void setUseSpace(int useSpace) {
        VirtualRegister.useSpace = useSpace;
    }

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    //更新使用者链的关系
    public void addUse(Use use){
        if(head==null){
            head=use;
            tail=use;
        }
        else if(head==tail){
            tail=use;
            head.setNextUser(tail);
            tail.setPreUser(head);
        }
        else{
            tail.setNextUser(use);
            use.setPreUser(tail);
            tail=use;
        }
    }

    public VirtualRegister getRegister() {
        return register;
    }

    public void setRegister(VirtualRegister register) {
        this.register = register;
    }

    public boolean isUseTmpRegister() {
        return useTmpRegister;
    }

    public void setUseTmpRegister(boolean useTmpRegister) {
        this.useTmpRegister = useTmpRegister;
    }

    public static Operand getRegister(MachineFunction function, Value value, int type) {
        Operand operand;
        if(value instanceof Constant constant){
            operand=ImmPool.getImm(constant);
        }
        else{
            VirtualRegister register=value.getVirtualRegister();
            if(register==null){
                register=new VirtualRegister(function.getVirRegister(),type,value);
                value.setVirtualRegister(register);
            }
            operand=register;
        }
        return operand;
    }

    //获取物理寄存器名称
    public String getPhysicRegisterName(){
        if(physicRegister!=null){
            return Register.getName(physicRegister.id);
        }
        else{
            if(register.stackBase==-1){
                return Register.getName(stackBase);
            }
            else{
                return register.getPhysicRegisterName();
            }
        }
    }

    //获取基于某个寄存器的偏移
    public String getOffsetAndBaseAdd(){
        if(stringBuilder==null){
            stringBuilder=new StringBuilder();
        }
        else{
            stringBuilder.setLength(0);
        }
        if(physicRegister!=null){
            stringBuilder.append(stackPosition).append("(").append(Register.getName(physicRegister.id)).append(")");
        }
        else{
            if(stackBase!=-1){
                stringBuilder.append(stackOffset).append("(").append(Register.getName(stackBase)).append(")");
            }
            else{
                VirtualRegister virtualRegister=this;
                while (virtualRegister.getRegister()!=null){
                    stackOffset+= virtualRegister.getStackPosition();
                    virtualRegister=virtualRegister.getRegister();
                }
                stackBase= virtualRegister.physicRegister.id;
                stringBuilder.append(stackOffset).append("(").append(Register.getName(stackBase)).append(")");
            }
        }
        return stringBuilder.toString();
    }
}
