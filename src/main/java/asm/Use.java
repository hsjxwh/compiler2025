package asm;

//主要用来维护虚拟寄存器和起使用者（当前维护指令使用者）的关系
public class Use {
    Use preUser=null;
    Use nextUser=null;
    MachineInstruction user;
    Operand operand;

    public Use(MachineInstruction user,Operand operand) {
        this.user = user;
        this.operand = operand;
    }

    public Use getPreUser() {
        return preUser;
    }

    public void setPreUser(Use preUser) {
        this.preUser = preUser;
    }

    public Use getNextUser() {
        return nextUser;
    }

    public void setNextUser(Use nextUser) {
        this.nextUser = nextUser;
    }

    //删除当前user，一般用于某ssa值更新它的虚拟寄存器(新为new，旧为old)的时候，更新后，遍历到某条使用old的指令user的时候，把user从old的使用者链中移除，并将user加入new的使用者链表中
    public void removeUserFromList(){
        if(preUser!=null){
            preUser.setNextUser(nextUser);
        }
        if(nextUser!=null){
            nextUser.setPreUser(preUser);
        }
    }
}