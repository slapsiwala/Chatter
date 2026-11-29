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
        showMessage(event.data);
    };
}

// when the user clicks Send (or presses Enter)
messageForm.addEventListener("submit", function (e) {
    e.preventDefault();

    const text = messageInput.value.trim();
    if (text === "") {
        return;
    }
    if (socket.readyState === WebSocket.OPEN) {
        // send it to the server as json, e.g. {"text":"hi"}
        socket.send(JSON.stringify({text: messageInput.value}));
    }
    messageInput.value = "";
});


function showMessage(json) {
    // deserialize the message
    let message = JSON.parse(json);

    // make a new line for the list
    let line = document.createElement("li");

    if (message.type === "system") {
        line.textContent = message.text;
        line.className = "notice";
    } else {
        let time = new Date(message.time).toLocaleTimeString([], {hour: "numeric", minute: "2-digit"});
        line.textContent = message.from + " (" + time + "): " + message.text;
    }

    // add the line to the bottom of the list
    messageList.appendChild(line);

    messageList.scrollTop = messageList.scrollHeight;
}

document.getElementById("register-button").addEventListener("click", async function () {
    let username = document.getElementById("name-input").value.trim();
    let password = document.getElementById("password-input").value.trim();

    try {
        let response = await fetch("/register", {
            method: "POST",
            body: new URLSearchParams({username: username, password: password}),
        });

        let responseText = await response.text();
        showMessage(responseText, response.ok);
    } catch (error) {
        showMessage("An error occurred, Please try again.", false);
    }
});

function showMessage(text, success) {

    let message = document.getElementById("form-message");
    message.textContent = text;
    if (success) {
        message.className = "success";
    } else {
        message.className = "error";
    }

}