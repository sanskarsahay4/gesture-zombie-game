package com.example.myapplication

data class Zombie(
    var x: Float,
    var y: Float,
    var health: Int = 100,
    var hitTime: Long = 0
)