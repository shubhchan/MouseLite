#include "../windows/protocol.hpp"
#include <cassert>
#include <iostream>
int main(){
 auto p=ml::decode({1,0,0,0,0x4e,0x61,0xbc,0,1,0,0,0});assert(p.type==ml::Hello&&p.a==12345678&&p.b==1);assert(!ml::valid(p));
 p=ml::decode({2,0,0,0,0xf4,0xff,0xff,0xff,30,0,0,0});assert(p.type==ml::Move&&p.a==-12&&p.b==30&&ml::valid(p));
 assert(ml::valid({ml::Button,1,1}));assert(!ml::valid({ml::Button,4,1}));assert(!ml::valid({ml::Key,0x5d,1}));assert(ml::valid({ml::Key,0x11,1}));assert(ml::valid({ml::Text,0xd83d,0}));assert(!ml::valid({ml::Text,65536,0}));assert(!ml::valid({ml::Move,4097,0}));assert(ml::valid({ml::Release,0,0}));assert(!ml::valid({99,0,0}));std::cout<<"C++ packet fixtures and validation passed\n";
}
