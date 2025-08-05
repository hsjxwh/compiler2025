.section .text
.global get_one
get_one:
.Lentry_get_one:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
.LendBlock_get_one:
	li a0,1
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
.global deepWhileBr
deepWhileBr:
.Lentry_deepWhileBr:
	addi sp,sp,-96
	sd ra,88(sp)
	sd s0,80(sp)
	addi s0,sp,80
	addw t0,a0,a1
	sw t0,-32(s0)
.L1_deepWhileBr:
	li t1,75
	lw t6,-32(s0)
	slt t2,t6,t1
	bnez t2,.L2_deepWhileBr
	j .L3_deepWhileBr
.L2_deepWhileBr:
	li t3,100
	lw t6,-32(s0)
	slt t4,t6,t3
	lw t6,-32(s0)
	sw t6,-36(s0)
	bnez t4,.L5_deepWhileBr
	j .L6_deepWhileBr
.L5_deepWhileBr:
	lw t6,-32(s0)
	addiw t5,t6,42
	li a2,99
	sgt a3,t5,a2
	sw t5,-40(s0)
	bnez a3,.L8_deepWhileBr
	j .L9_deepWhileBr
.L8_deepWhileBr:
	li t6,0
	sw a0,-44(s0)
	mv a0,t6
	sw t0,-48(s0)
	sw t1,-52(s0)
	sw t2,-56(s0)
	sw t3,-60(s0)
	sw t4,-64(s0)
	sw t5,-68(s0)
	call get_one
	mv a4,a0
	lw t5,-68(s0)
	lw t4,-64(s0)
	lw t3,-60(s0)
	lw t2,-56(s0)
	lw t1,-52(s0)
	lw t0,-48(s0)
	lw a0,-44(s0)
	li a5,1
	xor a6,a4,a5
	sw t5,-72(s0)
	beqz a6,.L11_deepWhileBr
	j .L12_deepWhileBr
.L11_deepWhileBr:
	li a7,168
	sw a7,-72(s0)
.L12_deepWhileBr:
	lw t6,-72(s0)
	sw t6,-40(s0)
.L9_deepWhileBr:
	lw t6,-40(s0)
	sw t6,-36(s0)
.L6_deepWhileBr:
	lw t6,-36(s0)
	sw t6,-32(s0)
	j .L1_deepWhileBr
.L3_deepWhileBr:
.L0_deepWhileBr:
.LendBlock_deepWhileBr:
	lw t6,-32(s0)
	mv a0,t6
	ld s0,80(sp)
	ld ra,88(sp)
	addi sp,sp,96
	ret 
.global main
main:
.Lentry_main:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	li t6,2
	mv a0,t6
	li t6,2
	mv a1,t6
	call deepWhileBr
	mv t0,a0
	mv a0,t0
	sw t0,-32(s0)
	call putint
	lw t0,-32(s0)
.LendBlock_main:
	li a0,0
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
