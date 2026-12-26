release  = 1

         .ifne release
         *= $0801
         ; SYS2061
         .byte $0b,$08,$ea,$07,$9e
         .byte $32,$30,$36,$31,0,0,0
         .endif

         .ifeq release
         *= $c000
         .endif

; RUN/STOP ... close program
; RESTORE ... return to TMP
; marks: 8 debug, 9 data, 0 defines

dbg_frame = 0 ; sync top of frame
dbg_trace  = 0 ; show exec time

screen   = $0400  ; text buffer
sprite_pointer   = screen+$03f8
sprite_data  = screen+$0400
video    = $2000  ; frame buffer
color    = $d800  ; color buffer
charrom_uc = $d000 ; upper case
charrom_lc = $d800 ; lower case
charrom  = charrom_lc
chardata = $4000  ; copy of charrom

sprite_x1    = $d000
sprite_y1    = $d001
sprite_x2    = $d002
sprite_y2    = $d003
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

jup      = 1
jdown    = 2
jleft    = 4
jright   = 8
jbtn1    = 16   ; Right SHIFT
jbtn2    = 32   ; RUN/STOP
jbtn3    = 64   ; SPACE
jbtn4    = 128  ; RETURN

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
putchar  = $e10c ; write ascii to screen
irqexit  = $ea81
reset    = $fce2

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

gfxtop   = 0
gfxbottom = 16

; 50 top of first line
; 250 bottom of last line
; gfxon
raster_top_line     = 251 ; gfxon
; gfxoff
raster_bottom_line  = 250-(8*(25-gfxbottom))

outrow   = 23
output   = outrow*40+screen
outcol   = outrow*40+color

textcol  = lblue
crsrcol  = yellow

trace     .macro
         .ifne dbg_trace
         lda #\1
         sta border
         .endif
         .endm

         jsr init

out      .macro
         lda #(\1-"@")
         jsr putc
         .endm

mainloop
         .block
         .if dbg_frame
         jsr waitframe
         .endif

         #trace white
         jsr graphupdate
         #trace lblue

         jmp mainloop
         .bend

set_lptr_to_row  .macro
         lda #<\1
         sta lptrlo
         lda #>\1
         sta lptrhi
         .endm

setpos   .macro
         lda #\1
         sta putcpos
         .endm

puts     .macro
source   .var \1
         ldx #0
         beq endloop1
output1
         jsr ascii2scr
         jsr putc
         inx
endloop1
         lda source,x
         cmp #$ff
         bne output1
         .endm

uiinit
         .block
         #set_lptr_to_row screen+(16*40)
         #setpos 10
         #puts intro1
         #setpos 40
         #puts intro2
         #setpos 80
         #puts intro3
         #setpos 120
         #puts intro4
         #setpos 160
         #puts intro5
         #setpos 200
         #puts intro6

         #set_lptr_to_row output
         #setpos 0
         #puts line1
         #setpos 40
         #puts line2
         jsr ui
         jsr crsrset
         rts

intro1   .text "sid voice 3 visualizer"
         .byte $ff
; intro2   .text "keys:"
;          .byte $ff
intro2   .text "a/d: cursor left/right "
         .byte $ff

intro4   .text "return: play/stop sound"
         .byte $ff

intro3   .text "w/s: increase/decrease "
         .text "value"
         .byte $ff

intro5   .text "space: toggle display"
         .text " (oscillator/hull)"
         .byte $ff

intro6   .text "shift: fast cursor "
         .text "movement"
         .byte $ff

line1    .text "freq: $0000   w:$00 "
         .text "adsr:$0000 "
         .text "on:$00"
         .byte $ff
line2    .text "pulse:$0000 vol:$00"
         .text " display:"
         .byte $ff
         .bend

tosci    .text "oscillator"
         .byte $ff
thull    .text "hull      "
         .byte $ff

ascii2scr
         .block
         cmp #64
         bmi done
         cmp #91
         bpl done
         sec
         sbc #"@"
         rts
done
         rts
         .bend

ui
         .block
         #setpos 6

         lda sfreq+1
         ldx sfreq
         jsr hexout16

         #setpos 16
         lda swave
         jsr hexout8

         #setpos 25
         lda sadsr+1
         ldx sadsr
         jsr hexout16

         #setpos 34
         lda sndon
         jsr hexout8

         #setpos 46
         lda spulse+1
         ldx spulse
         jsr hexout16


         #setpos 56
         lda svol
         jsr hexout8

         #setpos 68
         lda sidindex
         beq osci
         #puts thull
         rts
osci
         #puts tosci
         rts
         .bend

maski    .byte 0
maskpos  .byte 7,9,17
         .byte 26,27,28,29
         .byte 47,48,49,50,57,$ff
masklast .byte 11
; byte: 0
; lo/hi nibble: 1/2
; max value: 8.bit + max value (0..63)
; 1/2 chars: 7.bit clear/set
maskkind .byte 0,0,128+3
         .byte 64+2,64+1,64+2,64+1
         .byte 64+2,64+1,64+2,64+1
         .byte 128+15
maskdata .word sfreq+1,sfreq,swave
         .word sadsr+1,sadsr+1
         .word sadsr,sadsr
         .word spulse+1,spulse+1
         .word spulse,spulse
         .word svol

crsrpaint
         .block
         ldx maski
         ldy maskkind,x
         sty zp4lo
         ldy maskpos,x
         sta outcol,y
         bit zp4lo
         bvs done
         sta outcol+1,y
done     rts
         .bend

crsrset
         .block
         lda #crsrcol
         jmp crsrpaint
         .bend

crsrclear
         .block
         lda #textcol
         jmp crsrpaint
         .bend

left
         .block
         jsr crsrclear
         ldx maski
         beq wrap
         dec maski
         jmp crsrset
wrap     lda masklast
         sta maski
         jmp crsrset
         .bend

right
         .block
         jsr crsrclear
         ldx maski
         inx
         lda maskpos,x
         cmp #$ff
         beq wrap
         inc maski
         jmp crsrset
wrap     lda #0
         sta maski
         jmp crsrset
         .bend

maskload
         .block
         ldx maski
         txa
         asl a
         tax
         lda maskdata,x
         sta zp3lo
         lda maskdata+1,x
         sta zp3hi
         rts
         .bend

up
         .block
         jsr maskload
         jsr maskinc
         jmp sndupdate
         .bend

maskinc
         .block
         ldx maski
         lda maskkind,x
         sta zp4lo      ; flags
         and #%00111111 ; max value
         bne nibblelo
         jmp incbyte
nibblelo cmp #1
         bne nibblehi
         jmp incnl
nibblehi cmp #2
         bne limit
         jmp incnh
limit    ldy #0
         cmp (zp3lo),y
         beq wrap
         clc
         lda (zp3lo),y
         adc #1
         sta (zp3lo),y
         rts
wrap     lda #0
         sta (zp3lo),y
         rts
         .bend

incbyte
         .block
         ldy #0
         clc
         lda (zp3lo),y
         adc #1
         sta (zp3lo),y
         rts
         .bend

incnl
         .block
         ldy #0
         lda (zp3lo),y
         tax
         and #$f0
         sta nh+1 ; high nibble
         inx
         txa
         and #$0f
nh       ora #0
         sta (zp3lo),y
         rts
         .bend

incnh
         .block
         ldy #0
         lda (zp3lo),y
         tax
         and #$0f ; low nibble
         sta nl+1
         txa
         clc
         adc #$10
         and #$f0
nl       ora #0
         sta (zp3lo),y
         rts
         .bend

down
         .block
         jsr maskload
         jsr maskdec
         jmp sndupdate
         .bend

maskdec
         .block
         ldx maski
         lda maskkind,x
         sta zp4lo      ; flags
         and #%00111111 ; max value
         bne nibblelo
         jmp decbyte
nibblelo cmp #1
         bne nibblehi
         jmp decnl
nibblehi cmp #2
         bne limit
         jmp decnh
limit    ldy #0
         tax ; backup max value
         lda (zp3lo),y
         beq wrap
         sec
         lda (zp3lo),y
         sbc #1
         sta (zp3lo),y
         rts
wrap     txa
         sta (zp3lo),y
         rts
         .bend

decbyte
         .block
         ldy #0
         sec
         lda (zp3lo),y
         sbc #1
         sta (zp3lo),y
         rts
         .bend

decnl
         .block
         ldy #0
         lda (zp3lo),y
         tax
         and #$f0
         sta nh+1 ; high nibble
         dex
         txa
         and #$0f
nh       ora #0
         sta (zp3lo),y
         rts
         .bend

decnh
         .block
         ldy #0
         lda (zp3lo),y
         tax
         and #$0f ; low nibble
         sta nl+1
         txa
         sec
         sbc #$10
         and #$f0
nl       ora #0
         sta (zp3lo),y
         rts
         .bend

sfreq    .word $0400
swave    .byte 1
sadsr    .word $2485
spulse   .word $0800
svol     .byte 15

sndopen
         .block
         jmp sndupdate
         .bend

sndupdate
         .block
         lda svol
         sta sid_vol
         lda sadsr+1
         ; jsr swapnibble
         sta sid3_ad
         lda sadsr
         ; jsr swapnibble
         sta sid3_sr
         ldx sfreq
         ldy sfreq+1
         stx sid3_freq
         sty sid3_freq+1
         ldx spulse
         ldy spulse+1
         stx sid3_pulse
         sty sid3_pulse+1

         ldx swave
         jsr sndvoice

         lda sndwave
         ora sndon
         sta sid3_ctrl
         rts
         .bend

sndwave  .byte %00100000
sndon    .byte 0

sndplay
         .block
         lda #1
         sta sndon
         jmp sndupdate
         .bend

sndstop
         .block
         lda #0
         sta sndon
         jmp sndupdate
         .bend

sndtoggle
         .block
         lda sndon
         eor #1
         sta sndon
         jmp sndupdate
         .bend

sndfreq
         .block
         stx sid3_freq
         sty sid3_freq+1
         rts
         .bend

sndvoice
         .block
         lda #8
         inx
shift    asl a
         dex
         bne shift
         sta sndwave
         rts
         .bend

sndclose
         .block
         lda #0
         sta sid_vol
         lda #0
         sta sid3_ctrl
         rts
         .bend

virtualpad
         .block
         lda #$ff
         sta joy2ddr ; set as output

         ldy #0 ; new value for pad
         sty joy2 ; output 1 to all bits

         lda joy1 ; read keys
         cmp #$ff ; no key pressed?
         beq done

         ldx #0
         beq nextrow    ; jump

checkrow
         sta joy2
         bne nextcolumn ; jump

checkcolumn
         inx
         and joy1
         bne nextcolumn

         tya
         ora keytable,x
         tay

nextcolumn
         inx

         lda keytable,x
         bne checkcolumn

         inx
nextrow
         lda keytable,x
         bne checkrow
done
         lda #0
         sta joy2ddr ; set as input

         tya
         ; low active for joystick
         ; compatibility
         eor #$ff
         rts

         .bend

input
         .block
         lda keydelay
         beq skipdec
         dec keydelay
skipdec
         lda pad
         cmp #$ff
         beq done

         ldx #0
         beq endloop ; jump
next
         and pad
         bne skip
         txa
         pha
         jsr action
         pla
         tax
skip
         inx
endloop
         lda padmasks,x
         bne next
done
         rts
         .bend

action
         .block
         jsr keypress
         bne done
         txa
         asl a
         tax
         lda actions,x
         sta target+1
         lda actions+1,x
         sta target+2
target   jsr $ffff
         jmp ui
done     rts
         .bend

keypress ; zero to consume key
         .block
         lda pad
         and #jbtn1
         beq done
         lda keydelay
         bne done
         lda #4
         sta keydelay
         lda #0
done     rts
         .bend

button1  ; SHIFT
         .block
         rts
         .bend

button2  ; RETURN
         .block
         jmp sndtoggle
         .bend

button3  ; SPACE
         .block
         lda sidindex
         eor #1
         sta sidindex
         jmp ui
         .bend

button4  ; RUN/STOP
         .block
         jsr sndclose
         .ifne release
         jmp reset
         .endif
         .ifeq release
         jmp tmp ; exit to tmp
         .endif
         .bend

init
         .block
         lda #clear
         jsr putchar

         lda #blue
         sta border

         lda #blue
         sta background

         jsr inittables

         lda #(16*white+black)
         jsr gfxcolor
         jsr gfxclr
         jsr sndopen
         jsr graphinit
         jsr uiinit

         .ifeq release
         jsr nmi2tmp
         .endif

         jsr initirq

         rts
         .bend

nmi2tmp
         .block
         sei
         lda #<tmp
         sta nmi
         lda #>tmp
         sta nmi+1
         cli
         rts
         .bend

         ; line, handler
irqset   .macro
         lda #<\2
         sta irq
         lda #>\2
         sta irq+1
         lda #\1
         sta raster
         .endm

initirq
         .block
         sei
         #irqset raster_bottom_line,irqbottom
         lda rasterhi
         and #$7f
         sta rasterhi

         ; enable raster irq
         lda #$f1
         sta vic_imr

         ; disable timer irq
         lda #%01111111
         sta $dc0d

         cli
         rts
         .bend

irqack   .macro
         lda vic_irr
         sta vic_irr
         .endm

rdelay   .macro
         ; switch gfx on/off after
         ; begin of right border
         nop
         nop
         nop
         nop
         .endm

startframe .macro
         lda #1
         sta newframe
         .endm

irqtop
         .block
         #rdelay 

         jsr gfxon
         #trace red

         jsr virtualpad
         sta pad

         lda #$00
         sta joy2ddr
         lda joy2
         ora #%11100000
         and pad
         sta pad

         #trace green
         jsr input
done

         #irqack 
         #irqset raster_bottom_line,irqbottom
         #startframe 
         #trace lblue
         jmp irqexit
         .bend

irqbottom
         .block
         #rdelay 

         jsr gfxoff
         #trace green

         #irqack 
         #irqset raster_top_line,irqtop
         #trace lblue
         jmp irqexit
         .bend

waitframe
         .block
         ; wait for irq to set
         ; newframe to 1
loop     lda newframe
         beq loop
         lda #0
         sta newframe
         rts
         .bend

graphtop = 16

graphinit
         .block
         lda #graphtop
         ldx #160
fill     sta graph-1,x
         sta graph+160-1,x
         dex
         bne fill

line     = video+(80*8)

         lda #<line
         sta dest+1
         lda #>line
         sta dest+2

         ldy #32
loop
         lda #%11111111
dest     sta $ffff

         clc
         lda dest+1
         adc #8
         sta dest+1
         lda dest+2
         adc #0
         sta dest+2

         dey
         bne loop

         rts
         .bend

graphupdate
         .block

         ; clear
         ldx posx    ; xlo
         lda #0      ; xhi
         ldy graph,x ; y
         jsr setpixel

         ldx sidindex
         lda sid3_osc,x
         eor #$ff
         lsr a

         ldx posx
         sta graph,x
         tay

         lda #0 ; xhi
         jsr setpixel

         inc posx
         rts
posx     .byte 0
         .bend

sidindex .byte 0

gfxon
         .block
         lda #%00111011
         sta vic_ctrl1
         lda #%00011000
         sta vic_base
         rts
         .bend

gfxoff
         .block
         lda #%00011011
         sta vic_ctrl1
         lda #%00010101
         sta vic_base
         rts
         .bend

gfxclr
         .block
         lda #<video
         sta zp0lo
         lda #>video
         sta zp0hi
         lda #0
         ldx #$20
         ldy #0
fill     sta (zp0lo),y
         iny
         bne fill
         inc zp0hi
         dex
         bne fill
         rts
         .bend

gfxcolor
         .block
         ldx #gfxtop
loop
         ldy screen_low,x
         sty zp0lo
         ldy screen_high,x
         sty zp0hi

         ldy #39
fill     sta (zp0lo),y
         dey
         bpl fill

         inx
         cpx #gfxbottom
         bne loop

         rts
         .bend

setpixel
; uses: zp0, zp1
         .block
         stx posx
         sta posx+1
         sty posy

         lda posy
         and #%00000111
         sta index

         lda posx+1
         lsr a
         lda posx
         ror a
         lsr a
         lsr a
next
         sta column

         lda posy
         lsr a
         lsr a
         lsr a
         sta row
; compute pixel address
         ldx row
         lda t320_low,x
         sta zp0lo
         lda t320_high,x
         sta zp0hi

         lda #0
         sta zp1hi
         lda column
         asl a
         rol zp1hi
         asl a
         rol zp1hi
         asl a
         rol zp1hi
         sta zp1lo

         clc
         lda zp1lo
         adc zp0lo
         sta zp0lo
         lda zp1hi
         adc zp0hi
         sta zp0hi

         lda posx
         and #$07
         tax

         lda pixels,x
         ldy index
xor
         eor (zp0lo),y
         sta (zp0lo),y
         rts

posx     .word 0
posy     .byte 0
row      .byte 0
column   .byte 0
index    .byte 0
         .bend

pixels   .byte $80,$40,$20,$10
         .byte $08,$04,$02,$01

; init screen and color tables
inittables
         .block
         lda #40
         sta zp3lo
         lda #0
         sta zp3hi

         lda #<screen
         sta zp0lo
         lda #>screen
         sta zp0hi
         lda #<screen_low
         sta zp1lo
         lda #>screen_low
         sta zp1hi
         lda #<screen_high
         sta zp2lo
         lda #>screen_high
         sta zp2hi
         jsr jumptable

         lda #<color
         sta zp0lo
         lda #>color
         sta zp0hi
         lda #<color_low
         sta zp1lo
         lda #>color_low
         sta zp1hi
         lda #<color_high
         sta zp2lo
         lda #>color_high
         sta zp2hi
         jsr jumptable

         lda #<320
         sta zp3lo
         lda #>320
         sta zp3hi

         lda #<video
         sta zp0lo
         lda #>video
         sta zp0hi
         lda #<t320_low
         sta zp1lo
         lda #>t320_low
         sta zp1hi
         lda #<t320_high
         sta zp2lo
         lda #>t320_high
         sta zp2hi

jumptable
         ldy #0
; zp0 ... start
; zp1 ... table low
; zp2 ... table hi
; zp3 ... increment
copy
         lda zp0lo
lo       sta (zp1lo),y
         lda zp0hi
hi       sta (zp2lo),y

         clc
         lda zp0lo
         adc zp3lo
         sta zp0lo
         lda zp0hi
         adc zp3hi
         sta zp0hi

         iny
         cpy #25
         bne copy

         rts
         .bend

; a:  value
hexout8
         .block
         sta hexa
         stx hexx

         lda #"$"
         jsr putc

         lda hexa

         jsr hexbyte

         lda #" "
         jsr putc

         lda hexa
         ldx hexx
         rts
         .bend

hexout16 ; a/x hi/lo
         .block
         sta hexa
         stx hexx
         sty hexy

         lda #"$"
         jsr putc

         lda hexa
         jsr hexbyte

         lda hexx
         jsr hexbyte

         lda #" "
         jsr putc

         lda hexa
         ldx hexx
         ldy hexy
         rts
         .bend

hexbyte
         .block
         pha
         lsr a
         lsr a
         lsr a
         lsr a
         tax
         lda hex,x
         jsr putc

         pla
         and #$0f
         tax
         lda hex,x
         jsr putc
         rts
         .bend

putc
         .block
         sty sy

         ldy putcpos
         inc putcpos
         sta (lptrlo),y

         ldy sy
         rts
sy       .byte 0

         .bend

hexa     .byte 0
hexx     .byte 0
hexy     .byte 0

reserve  .macro
start
         *= start+\1
         .endm

padmasks .byte jleft,jright,jup,jdown
         .byte jbtn1,jbtn2,jbtn3,jbtn4,0

actions  .word left,right,up,down
         .word button1,button2,button3
         .word button4

; virtual game pad
;   w         jup
; a s d jleft jdown jright
; jbtn1  jbtn2 jbtn3 jbtn4
; RSHIFT ENTER SPACE RUN/STOP
pad      .byte $ff

keydelay .byte 0

dummy    .word 0

putcpos  .byte 0

newframe .byte 0


rcolor   .byte black,gray1,gray2,gray3
         .byte white,gray3,gray2,gray1

keytable
         ; row 1
         .byte %11111110
         .byte 2,jbtn2  ; RETURN
         .byte 0

         ; row 2
         .byte %11111101
         .byte 32,jdown ; S
         .byte 4,jleft  ; A
         .byte 2,jup    ; W
         .byte 0

         ; row 3
         .byte %11111011
         .byte 4,jright ; D
         .byte 0

         ; row 7
         .byte %10111111
         .byte 16,jbtn1 ; RSHIFT
         .byte 0

         ; row 8
         .byte %01111111
         .byte 16,jbtn3 ; SPACE
         .byte 128,jbtn4; RUN/STOP
         .byte 0

         ; end
         .byte 0

screen_low #reserve 25
screen_high #reserve 25
color_low  #reserve 25
color_high  #reserve 25
t320_low   #reserve 25
t320_high   #reserve 25
graph    #reserve 320

hex      .text "0123456789"
         .byte 1,2,3,4,5,6 ; A-F

         .end
