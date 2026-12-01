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
let currentChannel = "general";

joinForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    username = nameInput.value.trim();
    let password = document.getElementById("password-input").value;

    try {
        const response = await fetch("/login", {
            method: "POST",
            body: new URLSearchParams({username, password}),
        });

        if (!response.ok) {
            showMessage(await response.text(), false);
            return;
        }

        let sessionID = await response.text();

        joinScreen.hidden = true;
        chatScreen.hidden = false;

        connect(sessionID);
    } catch (error) {
        showMessage("Could not reach the server. Please try again.", false);
    }
});

function connect(sessionID) {
    const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";

    socket = new WebSocket(protocol + "//" + window.location.host + "/chat?sessionID=" + encodeURIComponent(sessionID));

    socket.onopen = function () {
        statusLabel.textContent = "Connected as " + username;
        messageInput.focus();
    };

    socket.onclose = function (e) {
        if (e.reason) {
            statusLabel.textContent = e.reason;
        } else {
            statusLabel.textContent = "Disconnected";
        }
    };

    socket.onmessage = function (event) {
        showChatMessage(event.data);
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


function showChatMessage(json) {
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

function switchChannel(channelName) {
    if (channelName === currentChannel) {
        return;
    }

    socket.send(JSON.stringify({text: "/join " + channelName}));

    document.getElementById("channel-" + currentChannel).classList.remove("active");
    document.getElementById("channel-" + channelName).classList.add("active");

    document.getElementById("channel-name").textContent = "#" + channelName;
    messageList.innerHTML = "";
    currentChannel = channelName;
}