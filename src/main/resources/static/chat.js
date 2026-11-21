const joinScreen = document.getElementById("join-screen");
const joinForm = document.getElementById("join-form");
const nameInput = document.getElementById("name-input");

const chatScreen = document.getElementById("chat-screen");
const statusLabel = document.getElementById("status");
const messageList = document.getElementById("messages");
const messageForm = document.getElementById("message-form");
const messageInput = document.getElementById("message-input");

let socket;
let username = "";

// when the user clicks Join
joinForm.addEventListener("submit", function (e) {
    e.preventDefault(); // otherwise the page reloads

    username = nameInput.value.trim();
    if (username === "") {
        return;
    }

    // hide the join box and show the chat
    joinScreen.hidden = true;
    chatScreen.hidden = false;

    connect();
});

function connect() {
    let protocol = "ws:";

    socket = new WebSocket(protocol + "//" + window.location.host + "/chat?name=" + encodeURIComponent(username));

    socket.onopen = function () {
        statusLabel.textContent = "Connected as " + username;
        messageInput.focus();
    };

    socket.onclose = function () {
        statusLabel.textContent = "Disconnected";
    };
    
    socket.onmessage = function (event) {
        console.log(event.data);
    };
}