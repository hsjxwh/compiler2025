package asm;

public class Operand {
    //当前数据的使用者链头,和ir的User不是一个类
    Use head=null;
    //当前虚拟寄存器的使用链尾
    Use tail=null;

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
}
