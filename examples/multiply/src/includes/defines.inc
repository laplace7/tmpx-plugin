color    = $d800  ; color buffer
charrom_uc = $d000 ; upper case
charrom_lc = $d800 ; lower case
charrom  = charrom_lc

sprite_x1    = $d000
sprite_y1    = $d001
sprite_x2    = $d002
sprite_y2    = $d003
sprite_x3    = $d004
sprite_y3    = $d005
sprite_x4    = $d006
sprite_y4    = $d007
sprite_x5    = $d008
sprite_y5    = $d009
sprite_x6    = $d00a
sprite_y6    = $d00b
sprite_x7    = $d00c
sprite_y7    = $d00d
sprite_x8    = $d00e
sprite_y8    = $d00f
sprite_xhi   = $d010
vic_ctrl1 = $d011
vic_ctrl2 = $d016
rasterhi = vic_ctrl1
raster   = $d012
sprite_enable = $d015
vic_base  = $d018
vic_irr   = $d019
vic_imr   = $d01a
border   = $d020
sprite_color = $d027
background = $d021

sprite_width = 24
sprite_height = 21

sid      = $d400
sid1_freq = $d400
sid1_pulse = $d402
sid1_ctrl = $d404
sid1_ad   = $d405
sid1_sr   = $d406

sid2_freq = $d407
sid2_pulse = $d409
sid2_ctrl = $d40b
sid2_ad   = $d40c
sid2_sr   = $d40d

sid3_freq = $d40e
sid3_pulse = $d410
sid3_ctrl = $d412
sid3_ad   = $d413
sid3_sr   = $d414

sid_vol   = $d418
sid3_osc  = $d41b
sid3_hul  = $d41c

sid_adc1  = $d419
sid_adc2  = $d41a

joy2     = $dc00
joy1     = $dc01
joy2ddr  = $dc02
joy1ddr  = $dc03

irq      = $0314
nmi      = $0318
tmp      = $0140 ; return to TMP

keycode  = $cb
ctrlkeys = $028d ; shift, cmd, ctrl

; rom
; BASIN = $ffcf
; BSOUT = $ffd2
GETIN = $ffe4
putchar  = $e10c ; write ascii to screen
irqexit  = $ea81
reset    = $fce2

home     = 19
clear    = 147

black    = 0
white    = 1
red      = 2
cyan     = 3
purple   = 4
green    = 5
blue     = 6
yellow   = 7
orange   = 8
brown    = 9
lred     = 10
gray1    = 11 ; dark
gray2    = 12
lgreen   = 13
lblue    = 14
gray3    = 15 ; light

jup      = 1
jdown    = 2
jleft    = 4
jright   = 8
jbtn1    = 16   ; Right SHIFT
jbtn2    = 32   ; RUN/STOP
jbtn3    = 64   ; SPACE
jbtn4    = 128  ; RETURN

; zero-page variables

zp0lo    = $08
zp0hi    = $09
zp1lo    = $22
zp1hi    = $23
zp2lo    = $24
zp2hi    = $25
lptrlo   = $d1 ; screen ptr to line
lptrhi   = $d2 ; containing crsr
cptrlo   = $f3 ; color ptr to line
cptrhi   = $f4 ; containgin crsr
zp3lo    = $fb
zp3hi    = $fc
zp4lo    = $fd
zp4hi    = $fe

; numbers
m1       = $ff ; -1
