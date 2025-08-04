.section .data
.global b
.align 2
b:
  .word 5
.global c
.align 2
c:
.word 6,7,8,9
  .size c,16

.section .text
.global main
main:
.Lentry_main:
	addi sp,sp,-288
	sd ra,280(sp)
	sd s0,272(sp)
	addi s0,sp,272
	j .L0_main
.L0_main:
	j .L2_main
.L2_main:
	li t6,3
	mv a0,t6
	call putint
	j .L3_main
.L3_main:
	li t6,3
	mv a0,t6
	call putint
	j .L1_main
.L1_main:
	li t6,1
	mv a0,t6
	call putint
	li t6,10
	mv a0,t6
	call putch
	li t0,1
	sw t0,-32(s0)
	j .L5_main
.L5_main:
	li t1,5
	lw t6,-32(s0)
	slt t2,t6,t1
	bnez t2,.L6_main
	j .L7_main
.L6_main:
	j .L9_main
.L9_main:
	j .L7_main
.L7_main:
	j .L4_main
.L4_main:
	lw t6,-32(s0)
	mv a0,t6
	call putint
	li t6,10
	mv a0,t6
	call putch
	j .L11_main
.L11_main:
	j .L13_main
.L13_main:
	j .L15_main
.L15_main:
	j .L17_main
.L17_main:
	j .L16_main
.L16_main:
	la t3,c
	li t6,1
	sw t6,8(t3)
	j .L19_main
.L19_main:
	li t6,0
	sw t6,-72(s0)
	li t6,9
	sw t6,-68(s0)
	li t6,0
	sw t6,-64(s0)
	li t6,0
	sw t6,-60(s0)
	li t6,0
	sw t6,-56(s0)
	li t6,0
	sw t6,-52(s0)
	li t6,0
	sw t6,-48(s0)
	li t6,0
	sw t6,-44(s0)
	li t6,8
	sw t6,-40(s0)
	li t6,3
	sw t6,-36(s0)
	li t6,0
	sw t6,-32(s0)
	li t6,0
	sw t6,-28(s0)
	li t6,0
	sw t6,-24(s0)
	li t6,0
	sw t6,-20(s0)
	li t6,0
	sw t6,-16(s0)
	li t6,0
	sw t6,-12(s0)
	li t6,0
	sw t6,-72(s0)
	li t6,0
	sw t6,-68(s0)
	j .L12_main
.L12_main:
	j .L21_main
.L21_main:
	lw t4,8(t3)
	beqz t4,.L24_main
	j .L25_main
.L24_main:
	li t6,0
	sw t6,-212(s0)
	li t6,0
	sw t6,-208(s0)
	li t6,0
	sw t6,-204(s0)
	li t6,0
	sw t6,-200(s0)
	li t6,0
	sw t6,-196(s0)
	li t6,0
	sw t6,-212(s0)
	li t6,0
	sw t6,-208(s0)
	li t6,0
	sw t6,-204(s0)
	li t6,0
	sw t6,-200(s0)
	li t6,0
	sw t6,-196(s0)
	li t6,2
	sw t6,-172(s0)
	li t6,1
	sw t6,-168(s0)
	li t6,8
	sw t6,-164(s0)
	li t6,0
	sw t6,-160(s0)
	li t6,0
	sw t6,-156(s0)
	li t6,0
	sw t6,-212(s0)
	li t6,0
	sw t6,-208(s0)
	li t6,0
	sw t6,-204(s0)
	li t6,0
	sw t6,-200(s0)
	li t6,0
	sw t6,-196(s0)
	li t6,0
	sw t6,-212(s0)
	li t6,0
	sw t6,-208(s0)
	li t6,0
	sw t6,-204(s0)
	li t6,0
	sw t6,-200(s0)
	li t6,0
	sw t6,-196(s0)
	li t6,0
	sw t6,-212(s0)
	li t6,0
	sw t6,-208(s0)
	li t6,0
	sw t6,-204(s0)
	li t6,0
	sw t6,-200(s0)
	li t6,0
	sw t6,-196(s0)
	li t6,0
	sw t6,-212(s0)
	li t6,0
	sw t6,-208(s0)
	li t6,0
	sw t6,-204(s0)
	li t6,0
	sw t6,-200(s0)
	li t6,0
	sw t6,-196(s0)
	lw t5,-172(s0)
	mv a0,t5
	call putint
	lw a0,-168(s0)
	lw a0,224(s0)
	mv a0,a0
	call putint
	lw a1,-164(s0)
	lw a0,228(s0)
	mv a0,a1
	call putint
	j .L25_main
.L25_main:
	j .L22_main
.L22_main:
	li t6,10
	mv a0,t6
	call putch
	la a2,b
	lw a3,0(a3)
	lw a0,232(s0)
	mv a0,a3
	call putint
	li t6,10
	mv a0,t6
	call putch
	lw a4,0(t3)
	lw a0,236(s0)
	mv a0,a4
	call putint
	lw a5,4(t3)
	lw a0,240(s0)
	mv a0,a5
	call putint
	lw a6,8(t3)
	lw a0,244(s0)
	mv a0,a6
	call putint
	lw a7,12(t3)
	lw a0,248(s0)
	mv a0,a7
	call putint
	li t6,10
	mv a0,t6
	call putch
	j .LendBlock_main
.LendBlock_main:
	li a0,0
	ld s0,272(sp)
	ld ra,280(sp)
	addi sp,sp,288
	ret 
