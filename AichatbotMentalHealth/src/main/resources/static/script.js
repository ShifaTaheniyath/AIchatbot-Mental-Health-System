class MentalHealthChat {
    constructor() {
        this.sessionId = localStorage.getItem('chatSession') || null;
        this.messages = [];

        if (!this.sessionId) {
            this.sessionId = "session_" + Date.now();
            localStorage.setItem("chatSession", this.sessionId);
        }

        this.init();
    }

    init() {
        this.bindEvents();
        this.loadMessages();
        this.scrollToBottom();
    }

    bindEvents() {
        const input = document.getElementById('message-input');
        const sendBtn = document.getElementById('send-btn');
        const helpBtn = document.getElementById('help-btn');
        const clearBtn = document.getElementById('clear-chat');
        const modal = document.getElementById('help-modal');
        const closeModal = document.querySelector('.close');

        // Enable send button
        input.addEventListener('input', () => {
            sendBtn.disabled = input.value.trim() === '';
        });

        // Send message
        sendBtn.addEventListener('click', () => this.handleSend());

        // Enter key
        input.addEventListener('keypress', (e) => {
            if (e.key === 'Enter') this.handleSend();
        });

        // Clear chat
        clearBtn.addEventListener('click', () => this.clearChat());

        // Open help modal
        helpBtn.addEventListener('click', () => {
            modal.style.display = 'flex';
        });

        // Close modal
        closeModal.addEventListener('click', () => {
            modal.style.display = 'none';
        });

        window.addEventListener('click', (e) => {
            if (e.target === modal) modal.style.display = 'none';
        });
    }

    handleSend() {
        const input = document.getElementById('message-input');
        const message = input.value.trim().toLowerCase();

        if (!message) return;

        this.addMessage(message, 'user');

        const reply = this.getBotReply(message);

        setTimeout(() => {
            this.addMessage(reply, 'bot');
        }, 500);

        input.value = '';
        document.getElementById('send-btn').disabled = true;
    }

    addMessage(text, sender) {
        const chat = document.getElementById('chat-messages');

        const msg = document.createElement('div');
        msg.className = `message ${sender}`;
        msg.innerHTML = `<div class="message-content">${text}</div>`;

        chat.appendChild(msg);
        chat.scrollTop = chat.scrollHeight;
    }

    getBotReply(message) {
        const mood = this.detectMood(message);
        this.trackMood(mood);

        if (this.isCrisis(message)) {
            this.showHelpResources();
            return "I'm really concerned about you. You're not alone ❤️ Please seek professional help immediately.";
        }

        switch (mood) {
            case "stress":
                return "You seem stressed. Try this: inhale 4 sec, hold 4 sec, exhale 6 sec. Repeat 5 times.";

            case "anxiety":
                return "I understand your anxiety. Let’s slow down together. Focus on your breathing 💙";

            case "sad":
                return "I'm really sorry you're feeling this way. I'm here to listen. Want to share more?";

            case "happy":
                return "That’s great to hear 😊 What made you feel this way?";

            case "sick":
                return "It sounds like you're unwell. Please rest, drink fluids, and consult a doctor if needed.";

            default:
                return "I'm here for you 💙 Tell me more.";
        }
    }

    detectMood(message) {
        if (message.includes("fever") || message.includes("sick")) return "sick";
        if (message.includes("stress") || message.includes("overwhelmed")) return "stress";
        if (message.includes("anxious") || message.includes("panic")) return "anxiety";
        if (message.includes("sad") || message.includes("depressed") || message.includes("lonely")) return "sad";
        if (message.includes("happy") || message.includes("good")) return "happy";

        return "neutral";
    }

    trackMood(mood) {
        this.messages.push({ mood, time: new Date() });
        localStorage.setItem("moodHistory", JSON.stringify(this.messages));
    }

    isCrisis(message) {
        const dangerWords = ["suicide", "kill myself", "end my life", "die"];
        return dangerWords.some(word => message.includes(word));
    }

    showHelpResources() {
        const modal = document.getElementById("help-modal");
        const resources = document.getElementById("help-resources");

        resources.innerHTML = `
            <div class="help-resource">📞 Helpline: 988 (US)</div>
            <div class="help-resource">🌍 https://www.opencounseling.com/suicide-hotlines</div>
            <div class="help-resource">💬 Talk to a licensed therapist</div>
        `;

        modal.style.display = "flex";
    }

    clearChat() {
        const chat = document.getElementById('chat-messages');

        chat.innerHTML = `
            <div class="welcome-message">
                <div class="welcome-text">
                    <div>👋 Welcome! I'm here to listen.</div>
                    <div style="font-size: 14px; opacity: 0.8; margin-top: 8px;">
                        This chat is 100% anonymous. Share anything.
                    </div>
                </div>
            </div>
        `;
    }

    loadMessages() {
        // optional for future use
    }

    scrollToBottom() {
        const chat = document.getElementById('chat-messages');
        chat.scrollTop = chat.scrollHeight;
    }
}

// INIT APP
document.addEventListener('DOMContentLoaded', () => {
    new MentalHealthChat();
});