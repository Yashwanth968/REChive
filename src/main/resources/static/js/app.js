document.addEventListener("DOMContentLoaded", () => {
    const guardian = document.querySelector("[data-vault-guardian]");
    if (guardian) {
        const messages = guardian.querySelector("[data-guardian-messages]");
        const welcome = guardian.querySelector("[data-guardian-welcome]");
        const form = guardian.querySelector("[data-guardian-form]");
        const chat = guardian.querySelector("[data-guardian-chat]");
        const toggles = guardian.querySelectorAll("[data-guardian-toggle]");

        const stats = {
            moments: Number(guardian.dataset.moments),
            projects: Number(guardian.dataset.projects),
            internships: Number(guardian.dataset.internships),
            evidence: Number(guardian.dataset.evidence),
            internshipProof: Number(guardian.dataset.internshipProof)
        };

        const greeting = () => {
            if (stats.moments === 0 && stats.projects === 0) {
                return "Aloha! Your vault is ready for its first galaxy-sized win. Add a project, internship, or any moment you want to remember!";
            }
            if (stats.evidence === 0) {
                return `Ooooh, ${stats.moments} moment${stats.moments === 1 ? "" : "s"} saved! Now let's attach a little proof so future-you remembers the details.`;
            }
            return `Aloha! Your vault has ${stats.moments} moment${stats.moments === 1 ? "" : "s"}, ${stats.evidence} proof file${stats.evidence === 1 ? "" : "s"}, and ${stats.internships} internship${stats.internships === 1 ? "" : "s"}. That's real progress—let's keep the galaxy growing!`;
        };

        const addMessage = (text, sender) => {
            const message = document.createElement("li");
            message.className = `guardian-message guardian-message-${sender}`;
            message.textContent = text;
            messages.append(message);
            messages.scrollTop = messages.scrollHeight;
        };

        const replyTo = (question) => {
            const normalized = question.toLowerCase();
            if (/\b(add|save|upload|attach|create)\b/.test(normalized)
                    || normalized.includes("how do i")
                    || normalized.includes("how to")) {
                return "Click the blue “+ Add proof” button at the top right, or “Add your latest win.” Choose a category (including Internship), add the details, and attach files like a certificate or work sample. Your uploads stay private!";
            }
            if (normalized.includes("roast")) {
                if (stats.moments === 0 && stats.projects === 0) {
                    return "Zero moments and zero projects?! My little orbit is wobbling! An empty vault has no galaxy treasures—tap “+ Add proof” before your wins become ancient space legends.";
                }
                if (stats.evidence === 0) {
                    return `${stats.moments} moment${stats.moments === 1 ? "" : "s"} saved, but zero proof files? The story is here, but the receipts are still floating in space! Add an attachment and make that progress shine.`;
                }
                return `Caught you with ${stats.moments} moments and ${stats.evidence} proof files already! My roast thrusters can't find an empty vault here—keep collecting those wins, galaxy hero.`;
            }
            if (normalized.includes("intern")) {
                return `Your vault has ${stats.internships} internship${stats.internships === 1 ? "" : "s"} and ${stats.internshipProof} attached internship proof file${stats.internshipProof === 1 ? "" : "s"}. Add another from “+ Add proof” by choosing the Internship category.`;
            }
            if (/\b(moment|project|stat|count|number)\b/.test(normalized)) {
                return `Your vault has ${stats.moments} moment${stats.moments === 1 ? "" : "s"}, ${stats.projects} project${stats.projects === 1 ? "" : "s"}, ${stats.internships} internship${stats.internships === 1 ? "" : "s"}, and ${stats.evidence} proof file${stats.evidence === 1 ? "" : "s"}.`;
            }
            if (normalized.includes("proof") || normalized.includes("file") || normalized.includes("evidence")) {
                return `You've saved ${stats.evidence} proof file${stats.evidence === 1 ? "" : "s"} in total, including ${stats.internshipProof} for internships. Attach certificates, offer letters, or work samples when you save a moment.`;
            }
            if (normalized.includes("journey") || normalized.includes("timeline") || normalized.includes("replay")) {
                return "Your Ohana of wins lives in My timeline, and Journey replay lets you revisit how your skills grew year by year. Open “Journey replay” in the left menu to take a look!";
            }
            if (normalized.includes("cool") || normalized.includes("motivat") || normalized.includes("encourag")) {
                if (stats.moments === 0) {
                    return "You’re one small step away from your first recorded win! Start with anything you’re proud of—even a class project or a new skill. Future-you will love having it saved. ✨";
                }
                return `Look at you go: ${stats.moments} moments, ${stats.projects} projects, and ${stats.internships} internships saved! That’s a whole constellation of effort, and you’re still growing. 🚀`;
            }
            return "Gaba kaba, let's turn that into a vault win! I can help with adding proof, internship counts, your saved evidence, or your journey replay.";
        };

        welcome.textContent = greeting();
        chat.hidden = false;
        guardian.classList.add("guardian-open");

        toggles.forEach((button) => {
            button.addEventListener("click", () => {
                const isOpen = guardian.classList.toggle("guardian-open");
                chat.hidden = !isOpen;
                if (isOpen) {
                    form.elements.question.focus();
                }
            });
        });

        guardian.querySelectorAll("[data-guardian-action]").forEach((button) => {
            button.addEventListener("click", () => {
                const action = button.dataset.guardianAction;
                const question = action === "add" ? "How do I add proof?"
                    : "Make me look cool!";
                addMessage(question, "user");
                addMessage(replyTo(question), "guide");
            });
        });

        form.addEventListener("submit", (event) => {
            event.preventDefault();
            const input = form.elements.question;
            const question = input.value.trim();
            if (!question) {
                return;
            }
            addMessage(question, "user");
            addMessage(replyTo(question), "guide");
            form.reset();
            input.focus();
        });
    }

    const fileInput = document.querySelector("#evidenceFiles");
    const fileLabel = document.querySelector("[data-file-label]");

    if (fileInput && fileLabel) {
        fileInput.addEventListener("change", () => {
            const files = Array.from(fileInput.files || []);
            if (files.length === 0) {
                fileLabel.textContent = "No files selected";
                return;
            }
            const totalSize = files.reduce((total, file) => total + file.size, 0);
            const sizeLabel = totalSize >= 1024 * 1024
                ? `${(totalSize / (1024 * 1024)).toFixed(1)} MB`
                : `${Math.max(1, Math.round(totalSize / 1024))} KB`;
            fileLabel.textContent = `${files.length} file${files.length === 1 ? "" : "s"} selected · ${sizeLabel}`;
        });
    }

    document.querySelectorAll("[data-autosubmit]").forEach((select) => {
        select.addEventListener("change", () => select.form?.requestSubmit());
    });
});
