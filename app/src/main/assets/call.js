// navigator.getUserMedia is deprecated; route it through mediaDevices.
navigator.getUserMedia = (constraints, ok, fail) =>
    navigator.mediaDevices.getUserMedia(constraints).then(ok).catch(fail || ((e) => console.log(e)))

let localVideo = document.getElementById("local-video")
let remoteVideo = document.getElementById("remote-video")

localVideo.style.opacity = 0
remoteVideo.style.opacity = 0

localVideo.onplaying = () => { localVideo.style.opacity = 1 }
remoteVideo.onplaying = () => { remoteVideo.style.opacity = 1 }

let peer
function init(userId) {
    peer = new Peer(userId, {

        port: 443,
        path: '/'
    })

    peer.on('open', () => {
        Android.onPeerConnected()
    })

    listen()
}

let localStream
let currentCall
let facing = "user"
localVideo.style.transform = "scaleX(-1)" // mirror the front camera, like WhatsApp
function listen() {
    peer.on('call', (call) => {

        navigator.getUserMedia({
            audio: true,
            video: { facingMode: "user" }
        }, (stream) => {
            localVideo.srcObject = stream
            localStream = stream

            call.answer(stream)
            currentCall = call
            showRemote(call)
        }, (err) => {
            // No camera/mic: still answer so this user can see the other person.
            console.log("getUserMedia failed: " + err)
            call.answer()
            showRemote(call)
        })
        
    })
}

function startCall(otherUserId) {
    navigator.getUserMedia({
        audio: true,
        video: { facingMode: "user" }
    }, (stream) => {

        localVideo.srcObject = stream
        localStream = stream

        const call = peer.call(otherUserId, stream)
        currentCall = call
        call.on('stream', (remoteStream) => {
            remoteVideo.srcObject = remoteStream

            remoteVideo.className = "primary-video"
            localVideo.className = "secondary-video"
        })

    })
}

function showRemote(call) {
    call.on('stream', (remoteStream) => {
        remoteVideo.srcObject = remoteStream
        remoteVideo.className = "primary-video"
        localVideo.className = "secondary-video"
    })
}

function toggleVideo(b) {
    if (!localStream) return
    if (b == "true") {
        localStream.getVideoTracks()[0].enabled = true
    } else {
        localStream.getVideoTracks()[0].enabled = false
    }
} 

function toggleAudio(b) {
    if (!localStream) return
    if (b == "true") {
        localStream.getAudioTracks()[0].enabled = true
    } else {
        localStream.getAudioTracks()[0].enabled = false
    }
} 

// Flip between front and back camera during a call.
async function switchCamera() {
    if (!localStream) return
    const old = localStream.getVideoTracks()[0]
    if (!old) return
    const wasEnabled = old.enabled
    const next = facing === "user" ? "environment" : "user"
    // Many phones can't open two cameras at once, so stop the old one first.
    old.stop()
    let track
    try {
        const s = await navigator.mediaDevices.getUserMedia({ video: { facingMode: { exact: next } } })
        track = s.getVideoTracks()[0]
        facing = next
    } catch (e) {
        console.log("switch failed: " + e)
        const s = await navigator.mediaDevices.getUserMedia({ video: { facingMode: facing } })
        track = s.getVideoTracks()[0]
    }
    track.enabled = wasEnabled
    localStream.removeTrack(old)
    localStream.addTrack(track)
    // A new stream object makes the preview pick up the new camera.
    localVideo.srcObject = new MediaStream(localStream.getTracks())
    localVideo.style.transform = facing === "user" ? "scaleX(-1)" : "none"
    if (currentCall && currentCall.peerConnection) {
        const sender = currentCall.peerConnection.getSenders().find(x => x.track && x.track.kind === "video")
        if (sender) sender.replaceTrack(track)
    }
}

// Tap the small video to swap it with the big one, like WhatsApp.
function swapIfSmall(e) {
    if (e.target.className !== "secondary-video") { Android.onTap(); return }
    const other = e.target === localVideo ? remoteVideo : localVideo
    other.className = "secondary-video"
    e.target.className = "primary-video"
}
document.addEventListener("click", swapIfSmall)
