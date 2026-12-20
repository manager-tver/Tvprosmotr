package ru.tohavpn.tohatv.data

class NoPlaylistException : Exception("no playlist")

class EmptyPlaylistException : Exception("empty playlist")

class InvalidPlaylistUrlException : Exception("invalid url")

class PlaylistFetchException(val code: Int) : Exception("http $code")
