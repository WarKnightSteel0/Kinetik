package com.example.data.local

import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind

object SeedCatalog {
    fun initialItems(): List<MediaItemEntity> {
        val baseTime = 1766000000000L
        return listOf(
            MediaItemEntity(
                id = "cc_tears_of_steel",
                title = "Big Buck Bunny HD",
                creator = "Blender Foundation",
                category = "Open Cinema",
                description = "Iconic Creative Commons animated featurette streamed ad-free from Internet Archive with full HTTP Range offline caching and background audio continuity.",
                streamUrl = "https://archive.org/download/BigBuckBunny_124/Content/big_buck_bunny_720p_surround.mp4",
                artworkKey = "cosmos",
                durationMs = 596_000L,
                resolutionLabel = "720p • Surround",
                codecLabel = "MP4 • H.264",
                mediaKind = MediaKind.VIDEO.name,
                isFeatured = true,
                totalBytes = 61_878_609L,
                addedAt = baseTime + 1
            ),
            MediaItemEntity(
                id = "cc_sintel",
                title = "Sintel",
                creator = "Blender Studio",
                category = "Open Cinema",
                description = "An epic animated featurette following a lone traveler across frozen passes and volcanic ruins. Licensed under Creative Commons Attribution.",
                streamUrl = "https://archive.org/download/Sintel/sintel-2048-surround.mp4",
                artworkKey = "alpine",
                durationMs = 888_000L,
                resolutionLabel = "2K • Surround",
                codecLabel = "MP4 • H.264",
                mediaKind = MediaKind.VIDEO.name,
                isFeatured = false,
                totalBytes = 310_674_005L,
                addedAt = baseTime + 2
            ),
            MediaItemEntity(
                id = "cc_elephants_dream",
                title = "Elephants Dream",
                creator = "Orange Open Movie",
                category = "Open Cinema",
                description = "Surreal architectural short exploring mechanical space, memory, and monumental brutalist machinery.",
                streamUrl = "https://archive.org/download/ElephantsDream/ed_1024_512kb.mp4",
                artworkKey = "brutalist",
                durationMs = 653_000L,
                resolutionLabel = "1024w • Open",
                codecLabel = "MP4 • H.264",
                mediaKind = MediaKind.VIDEO.name,
                isFeatured = false,
                totalBytes = 47_065_346L,
                addedAt = baseTime + 3
            ),
            MediaItemEntity(
                id = "cc_audio_modular_01",
                title = "Analog Drift — Session I",
                creator = "SoundHelix Open Lab",
                category = "Audio Decks",
                description = "Continuous generative modular synthesis mastered for uninterrupted screen-off background playback.",
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                artworkKey = "synth",
                durationMs = 372_000L,
                resolutionLabel = "320 kbps",
                codecLabel = "MP3 • Stereo",
                mediaKind = MediaKind.AUDIO.name,
                isFeatured = false,
                totalBytes = 8_945_229L,
                addedAt = baseTime + 4
            ),
            MediaItemEntity(
                id = "cc_big_buck_bunny",
                title = "Kinetic Horizon Reel",
                creator = "SampleLib Open Lab",
                category = "Motion Reels",
                description = "Crisp 30-second high-definition motion clip ideal for verifying instant offline vault caching and mini-player morph transitions.",
                streamUrl = "https://download.samplelib.com/mp4/sample-30s.mp4",
                artworkKey = "alpine",
                durationMs = 30_000L,
                resolutionLabel = "1080p • 30fps",
                codecLabel = "MP4 • H.264",
                mediaKind = MediaKind.VIDEO.name,
                isFeatured = false,
                totalBytes = 21_657_943L,
                addedAt = baseTime + 5
            ),
            MediaItemEntity(
                id = "cc_for_bigger_escapes",
                title = "Botanical Macro Study",
                creator = "MDN CC0 Archive",
                category = "Motion Reels",
                description = "Lightweight CC0 macro reel built for instant zero-latency offline caching and scrubbing tests.",
                streamUrl = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
                artworkKey = "brutalist",
                durationMs = 5_000L,
                resolutionLabel = "CC0 • Fast",
                codecLabel = "MP4 • H.264",
                mediaKind = MediaKind.VIDEO.name,
                isFeatured = false,
                totalBytes = 1_128_375L,
                addedAt = baseTime + 6
            ),
            MediaItemEntity(
                id = "cc_audio_modular_02",
                title = "Night Bus Telemetry",
                creator = "SoundHelix Open Lab",
                category = "Audio Decks",
                description = "Hypnotic sequenced pulse built for deep focus sessions and seamless MediaSession lockscreen control.",
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                artworkKey = "cosmos",
                durationMs = 425_000L,
                resolutionLabel = "320 kbps",
                codecLabel = "MP3 • Stereo",
                mediaKind = MediaKind.AUDIO.name,
                isFeatured = false,
                totalBytes = 10_222_911L,
                addedAt = baseTime + 7
            ),
            MediaItemEntity(
                id = "cc_for_bigger_blazes",
                title = "Forest Canopy Teaser",
                creator = "Blender Test Archive",
                category = "Motion Reels",
                description = "Fast 10-second 720p H.264 clip engineered to verify smooth TextureView resizing, cache hits, and zero-drop scrubbing.",
                streamUrl = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/720/Big_Buck_Bunny_720_10s_2MB.mp4",
                artworkKey = "synth",
                durationMs = 10_000L,
                resolutionLabel = "720p • Fast",
                codecLabel = "MP4 • H.264",
                mediaKind = MediaKind.VIDEO.name,
                isFeatured = false,
                totalBytes = 1_978_137L,
                addedAt = baseTime + 8
            ),
            MediaItemEntity(
                id = "cc_audio_modular_03",
                title = "Warm Tape Horizon",
                creator = "SoundHelix Open Lab",
                category = "Audio Decks",
                description = "Ambient harmonic loop engineered for zero-gap repeat mode and low-power offline decoding.",
                streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                artworkKey = "alpine",
                durationMs = 344_000L,
                resolutionLabel = "320 kbps",
                codecLabel = "MP3 • Stereo",
                mediaKind = MediaKind.AUDIO.name,
                isFeatured = false,
                totalBytes = 8_258_104L,
                addedAt = baseTime + 9
            )
        )
    }
}
