#pragma once
#include <cstdint>
#include <array>
namespace ml {
constexpr int port=47123, version=1;
enum Type { Hello=1, Move=2, Button=3, Wheel=4, Key=5, Text=6, Release=7, Ping=8 };
struct Packet { int32_t type,a,b; };
inline int32_t i32(const unsigned char* p){uint32_t n=uint32_t(p[0])|(uint32_t(p[1])<<8)|(uint32_t(p[2])<<16)|(uint32_t(p[3])<<24);return static_cast<int32_t>(n);}
inline Packet decode(const std::array<unsigned char,12>& b){return {i32(b.data()),i32(b.data()+4),i32(b.data()+8)};}
inline bool validKey(int32_t k){return k==8||k==9||k==13||k==16||k==17||k==18||k==27||k==32||(k>=0x21&&k<=0x28)||k==0x2d||k==0x2e||(k>=0x30&&k<=0x39)||(k>=0x41&&k<=0x5a)||k==0x5b||(k>=0x60&&k<=0x7b);}
inline bool valid(Packet p){switch(p.type){case Move:return p.a>=-4096&&p.a<=4096&&p.b>=-4096&&p.b<=4096;case Button:return p.a>=1&&p.a<=3&&(p.b==0||p.b==1);case Wheel:return p.a>=-12000&&p.a<=12000&&p.b>=-12000&&p.b<=12000;case Key:return validKey(p.a)&&(p.b==0||p.b==1);case Text:return p.a>=32&&p.a<=65535&&p.b==0;case Release:case Ping:return p.a==0&&p.b==0;default:return false;}}
}
