.section .data
.global a
.align 2
a:
  .word 7

.section .text
.global func
func:
.Lentry_func:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	la t0,a
	lw t1,0(t0)
	li t6,1
	xor t2,t6,t1
	beqz t2,.L1_func
	j .L2_func
.L1_func:
	li t3,1
	sw t3,-32(s0)
	j .LendBlock_func
.L2_func:
	li t4,0
	sw t4,-32(s0)
.LendBlock_func:
	lw t6,-32(s0)
	mv a0,t6
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
.global main
main:
.Lentry_main:
	addi sp,sp,-128
	sd ra,120(sp)
	sd s0,112(sp)
	addi s0,sp,112
	sw t4,-32(s0)
	sw t4,-36(s0)
.L1_main:
	li t0,100
	lw t6,-36(s0)
	slt t1,t6,t0
	bnez t1,.L2_main
	j .L3_main
.L2_main:
	sw t0,-40(s0)
	sw t1,-44(s0)
	call func
	mv t2,a0
	lw t1,-44(s0)
	lw t0,-40(s0)
	xor t3,t2,t3
	lw t6,-32(s0)
	sw t6,-48(s0)
	beqz t3,.L5_main
	j .L6_main
.L5_main:
	lw t6,-32(s0)
	addw t4,t6,t3
	sw t4,-48(s0)
.L6_main:
.L4_main:
	lw t6,-36(s0)
	addw t5,t6,t3
	lw t6,-48(s0)
	sw t6,-32(s0)
	sw t5,-36(s0)
	j .L1_main
.L3_main:
.L0_main:
	li a0,100
	lw t6,-32(s0)
	slt a1,t6,a0
	bnez a1,.L8_main
	j .L9_main
.L8_main:
	mv a0,t3
	sw t0,-52(s0)
	sw t1,-56(s0)
	sw t2,-60(s0)
	sw a0,-64(s0)
	sw a1,-68(s0)
	sw t3,-72(s0)
	sw t4,-76(s0)
	sw t5,-80(s0)
	call putint
	lw t5,-80(s0)
	lw t4,-76(s0)
	lw t3,-72(s0)
	lw a1,-68(s0)
	lw a0,-64(s0)
	lw t2,-60(s0)
	lw t1,-56(s0)
	lw t0,-52(s0)
	j .L10_main
.L9_main:
	mv a0,t4
	sw t0,-84(s0)
	sw t1,-88(s0)
	sw t2,-92(s0)
	sw a0,-96(s0)
	sw a1,-100(s0)
	sw t3,-104(s0)
	sw t4,-108(s0)
	sw t5,-112(s0)
	call putint
	lw t5,-112(s0)
	lw t4,-108(s0)
	lw t3,-104(s0)
	lw a1,-100(s0)
	lw a0,-96(s0)
	lw t2,-92(s0)
	lw t1,-88(s0)
	lw t0,-84(s0)
.L10_main:
.L7_main:
.LendBlock_main:
	mv a0,t4
	ld s0,112(sp)
	ld ra,120(sp)
	addi sp,sp,128
	ret 
