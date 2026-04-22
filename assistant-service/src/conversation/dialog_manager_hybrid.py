# Hybrid Dialog Manager:groq(llma) AI for understanding + structured flow for booking logic.
# Gemini handles: intent extraction, entity extraction, natural response generation.
# Code handles: booking flow steps, API calls, state management, validation.

from src.conversation import gemini_client, conversation_history
from src.conversation.gemini_client import generate_preconsultation_summary, generate_reschedule_summary
from src.conversation.intent_extractor import IntentExtractor
from src.session.mapping_store import MappingStore
from src.orchestration import appointment_api, user_api
from src.orchestration.specialty_api import fetch_specialties
import logging
import os
import datetime

logger = logging.getLogger("assistant.dialog")
logging.basicConfig(level=logging.INFO)

# In-memory state store (replace with Redis/DB for prod)
_user_states = {}
_mapping_store = MappingStore()

# Check if Gemini is available
_USE_LLM = bool(os.environ.get("GROQ_API_KEY", ""))


class DialogManager:
    # Triage levels (1 = most urgent, 5 = least urgent), modeled after the
    # Emergency Severity Index (ESI) used in real hospital triage:
    #   1 — Resuscitation: life-threatening, needs immediate care
    #   2 — Emergent: high risk, severe pain, or altered mental status
    #   3 — Urgent: multiple resources needed, moderate severity
    #   4 — Less urgent: single resource needed, mild-moderate symptoms
    #   5 — Non-urgent: routine visit, minor complaints
    SYMPTOM_SEVERITY = {
        # Triage 1 – life-threatening
        "chest pain":           1,
        "seizures":             1,
        "fainting":             1,
        "blood in stool":       1,
        "blood in urine":       1,
        # Triage 2 – emergent / severe
        "shortness of breath":  2,
        "palpitations":         2,
        "unstable blood pressure": 2,
        "vision problems":      2,
        "numbness":             2,
        "loss of balance":      2,
        "night sweats":         2,
        # Triage 3 – urgent / moderate
        "dizziness":            3,
        "vertigo":              3,
        "fever":                3,
        "chills":               3,
        "abdominal pain":       3,
        "nausea":               3,
        "vomiting":             3,
        "painful urination":    3,
        "pelvic pain":          3,
        "ear pain":             3,
        "eye pain":             3,
        "frequent urination":   3,
        "tingling":             3,
        # Triage 4 – less urgent
        "headache":             4,
        "back pain":            4,
        "joint pain":           4,
        "muscle pain":          4,
        "joint swelling":       4,
        "diarrhea":             4,
        "constipation":         4,
        "bloating":             4,
        "cough":                4,
        "wheezing":             4,
        "sore throat":          4,
        "nasal congestion":     4,
        "fatigue":              4,
        "hearing loss":         4,
        "memory problems":      4,
        "depression":           4,
        "anxiety":              4,
        "sleep problems":       4,
        # Triage 5 – non-urgent
        "skin rash":            5,
        "itching":              5,
        "skin lesions":         5,
        "acne":                 5,
    }

    SYMPTOM_SPECIALTY_MAP = {
        "chest pain": ["Cardiology"],
        "palpitations": ["Cardiology"],
        "unstable blood pressure": ["Cardiology", "Nephrology"],
        "fainting": ["Cardiology", "Neurology"],
        "shortness of breath": ["Pulmonology", "Cardiology"],
        "cough": ["Pulmonology"],
        "wheezing": ["Pulmonology"],
        "headache": ["Neurology"],
        "dizziness": ["Neurology", "ENT"],
        "vertigo": ["ENT", "Neurology"],
        "seizures": ["Neurology"],
        "numbness": ["Neurology"],
        "tingling": ["Neurology"],
        "loss of balance": ["Neurology"],
        "memory problems": ["Neurology"],
        "fever": ["General Medicine", "Infectious Diseases"],
        "chills": ["Infectious Diseases"],
        "fatigue": ["General Medicine", "Endocrinology"],
        "night sweats": ["Infectious Diseases", "Oncology"],
        "abdominal pain": ["Gastroenterology"],
        "nausea": ["Gastroenterology"],
        "vomiting": ["Gastroenterology"],
        "diarrhea": ["Gastroenterology"],
        "constipation": ["Gastroenterology"],
        "bloating": ["Gastroenterology"],
        "blood in stool": ["Gastroenterology"],
        "back pain": ["Orthopedics"],
        "joint pain": ["Rheumatology"],
        "muscle pain": ["Rheumatology"],
        "joint swelling": ["Rheumatology"],
        "skin rash": ["Dermatology"],
        "itching": ["Dermatology"],
        "skin lesions": ["Dermatology"],
        "acne": ["Dermatology"],
        "vision problems": ["Ophthalmology"],
        "eye pain": ["Ophthalmology"],
        "ear pain": ["ENT"],
        "hearing loss": ["ENT"],
        "sore throat": ["ENT"],
        "nasal congestion": ["ENT"],
        "frequent urination": ["Urology", "Endocrinology"],
        "painful urination": ["Urology"],
        "blood in urine": ["Urology", "Nephrology"],
        "pelvic pain": ["Gynecology", "Urology"],
        "anxiety": ["Psychiatry"],
        "depression": ["Psychiatry"],
        "sleep problems": ["Psychiatry", "Neurology"],
    }
    _specialties_cache = None

    def __init__(self):
        self.rules_extractor = IntentExtractor()  # Keep as fallback

    def _get_specialties(self):
        if DialogManager._specialties_cache is None:
            specialties = fetch_specialties()
            backend_to_display = {}
            for s in specialties:
                display = s.strip().capitalize() if s else s
                backend_to_display[s] = display
            DialogManager._specialties_cache = backend_to_display
        return DialogManager._specialties_cache

    def _get_specialty_list(self):
        """Get flat list of display specialty names."""
        backend_to_display = self._get_specialties()
        return [backend_to_display[b] for b in backend_to_display]

    def _extract_intent(self, message: str) -> dict:
        """Extract intent and entities — uses Groq/Llama if available, falls back to rules."""
        if _USE_LLM:
            try:
                specialties = self._get_specialty_list()
                result = gemini_client.extract_intent_entities(message, specialties)
                if result and result.get("intent"):
                    return result
            except Exception as e:
                logger.warning(f"LLM extraction failed, falling back to rules: {e}")
        # Fallback to rules-based
        return self.rules_extractor.extract_intent_entities(message)

    def _generate_reply(self, step: str, context: dict, user_id: str, fallback: str) -> str:
        """Generate a natural reply using Groq/Llama, with a hardcoded fallback."""
        if _USE_LLM:
            try:
                history = conversation_history.get_history(user_id)
                reply = gemini_client.generate_response(step, context, history)
                if reply:
                    return reply
            except Exception as e:
                logger.warning(f"Gemini response failed, using fallback: {e}")
        return fallback

    def _reply(self, user_id: str, message: str, reply: str) -> str:
        """Record both user message and assistant reply in history, then return reply."""
        conversation_history.add_message(user_id, "user", message)
        conversation_history.add_message(user_id, "assistant", reply)
        return reply

    def handle_message(self, user_id: str, message: str) -> str:
        logger.info(f"user_id={user_id}, message='{message}'")

        # Load or initialize user state
        state = _user_states.get(user_id, {"current_flow": None, "step": None, "collected": {}})

        # Extract intent/entities (Gemini or rules)
        result = self._extract_intent(message)
        intent = result.get("intent")
        entities = result.get("entities", {})

        # Handle greetings
        if intent == "GREETING" or (not state["current_flow"] and message.strip().lower() in ("hi", "hello", "hey")):
            patient_profile = user_api.fetch_patient_profile({"user_id": user_id}, user_id)
            name = patient_profile.get("firstName") if patient_profile else None
            ctx = {"patient_name": name}
            fallback = f"Hi {name}! 👋\n\nHow can I help you today?" if name else "Hi there! 👋\n\nHow can I help you today?"
            reply = self._generate_reply("greeting", ctx, user_id, fallback)
            return self._reply(user_id, message, reply)

        # Handle confirmation/navigation entities when in a flow
        if state.get("current_flow") and entities.get("confirmation"):
            if entities["confirmation"] == "yes":
                entities["_confirm"] = True
            elif entities["confirmation"] == "no":
                entities["_deny"] = True
        if state.get("current_flow") and entities.get("navigation"):
            if entities["navigation"] == "later":
                entities["_later"] = True
            elif entities["navigation"] == "earlier":
                entities["_earlier"] = True

        # Start new BOOK flow
        if intent == "BOOK":
            print(f"[DialogManager] New flow detected: {intent}")
            state = {"current_flow": "book", "step": None, "collected": {}}
            # Preserve detected entities
            if entities.get("specialty"):
                state["collected"]["specialty"] = entities["specialty"]
            if entities.get("symptoms"):
                state["collected"]["symptoms"] = entities["symptoms"]
            if entities.get("visit_type"):
                state["collected"]["visit_type"] = entities["visit_type"]
            _user_states[user_id] = state
        elif intent in ("CANCEL", "RESCHEDULE") and state.get("current_flow") == "book" and state.get("step") == "doctor_slot_proposal":
            # User wants to change the date/time during booking — treat as "show me another slot"
            entities["_later"] = True
        elif intent == "CANCEL":
            print(f"[DialogManager] New flow detected: CANCEL")
            state = {"current_flow": "cancel", "step": None, "collected": {}}
            _user_states[user_id] = state
        elif intent == "RESCHEDULE":
            print(f"[DialogManager] New flow detected: RESCHEDULE")
            state = {"current_flow": "reschedule", "step": None, "collected": {}}
            _user_states[user_id] = state
        else:
            # Not a new intent — merge entities into current state
            if entities.get("specialty") and "specialty" not in state.get("collected", {}):
                # Don't blindly accept specialty when waiting for suggestion confirmation
                # (LLM may hallucinate specialty="yes" from confirmation words)
                if state.get("step") != "suggested_specialty":
                    state.setdefault("collected", {})["specialty"] = entities["specialty"]
            if entities.get("symptoms") and "symptoms" not in state.get("collected", {}):
                state.setdefault("collected", {})["symptoms"] = entities["symptoms"]
            if entities.get("refuse_suggestion"):
                state.setdefault("collected", {})["_refuse"] = True

        # =====================
        # BOOK FLOW (step-by-step with Gemini responses)
        # =====================
        if state.get("current_flow") == "book":
            return self._handle_book_flow(user_id, message, state, entities)

        # =====================
        # CANCEL FLOW
        # =====================
        if state.get("current_flow") == "cancel":
            return self._handle_cancel_flow(user_id, message, state, entities)

        # =====================
        # RESCHEDULE FLOW
        # =====================
        if state.get("current_flow") == "reschedule":
            return self._handle_reschedule_flow(user_id, message, state, entities)

        # Fallback
        reply = self._generate_reply("fallback", {"message": message}, user_id,
            "I'm here to help you book, reschedule, or cancel an appointment. Just let me know what you need! 😊")
        return self._reply(user_id, message, reply)

    def _handle_book_flow(self, user_id: str, message: str, state: dict, entities: dict) -> str:
        collected = state["collected"]

        # ── Step 0: Collect symptoms (only if no specialty detected) ──
        if "symptoms" not in collected and "specialty" not in collected:
            # Check if user just provided a specialty in this message
            if entities.get("specialty"):
                collected["specialty"] = entities["specialty"]
                state["step"] = None
                _user_states[user_id] = state
                # Fall through to doctor search
            else:
                if state.get("step") != "symptoms":
                    state["step"] = "symptoms"
                    _user_states[user_id] = state
                    reply = self._generate_reply("ask_symptoms", {}, user_id,
                        "Sure! What symptoms are you experiencing, or which specialty do you need? 😊")
                    return self._reply(user_id, message, reply)

                # User responded with symptoms (or a specialty in natural language)
                if entities.get("specialty"):
                    collected["specialty"] = entities["specialty"]
                    state["step"] = None
                    _user_states[user_id] = state
                    # Fall through to doctor search
                elif message.strip():
                    collected["symptoms"] = message.strip()
                    state["step"] = None
                    _user_states[user_id] = state

                    # Try to suggest specialty from symptoms
                    suggested = self._suggest_specialties(collected["symptoms"])
                    if suggested:
                        backend_to_display = self._get_specialties()
                        specialties_display = [backend_to_display[b] for b in backend_to_display]
                        available = [s for s in suggested if s in specialties_display]
                        if available:
                            state["step"] = "suggested_specialty"
                            state["suggested_specialties"] = available
                            _user_states[user_id] = state
                            ctx = {"symptoms": collected["symptoms"], "suggestions": available}
                            fallback = f"Based on your symptoms, I'd suggest: {', '.join(available)}.\n\nWould you like to pick one, or see all specialties?"
                            reply = self._generate_reply("suggest_specialty", ctx, user_id, fallback)
                            return self._reply(user_id, message, reply)
                    # No match — fall through to specialty list
                else:
                    reply = self._generate_reply("ask_symptoms_retry", {}, user_id,
                        "Could you describe your symptoms or tell me which specialty you need?")
                    return self._reply(user_id, message, reply)

        # ── Handle suggested specialty response ──
        if state.get("step") == "suggested_specialty":
            suggestions = state.get("suggested_specialties", [])
            # Check for refusal
            if entities.get("refuse_suggestion") or collected.get("_refuse"):
                collected.pop("_refuse", None)
                collected.pop("symptoms", None)
                collected.pop("specialty", None)
                state["step"] = "symptoms"
                _user_states[user_id] = state
                reply = self._generate_reply("refuse_suggestion", {}, user_id,
                    "No problem! Let's try again — what symptoms are you having?")
                return self._reply(user_id, message, reply)

            # Check confirmation FIRST — LLM may return specialty="yes" for confirmations
            if entities.get("_confirm") or entities.get("confirmation") == "yes":
                # User confirmed the suggestion — pick the first (or only) one
                if len(suggestions) == 1:
                    collected["specialty"] = suggestions[0]
                    state["step"] = None
                    _user_states[user_id] = state
                else:
                    reply = self._generate_reply("suggest_specialty_retry", {"suggestions": suggestions}, user_id,
                        f"Which one would you like? {', '.join(suggestions)}")
                    return self._reply(user_id, message, reply)
            elif entities.get("specialty") and entities["specialty"].lower() in [s.lower() for s in suggestions]:
                # User picked a specialty by name that matches a suggestion
                matched = next(s for s in suggestions if s.lower() == entities["specialty"].lower())
                collected["specialty"] = matched
                state["step"] = None
                _user_states[user_id] = state
            else:
                user_input = message.strip().lower()
                # Match by name
                matched = False
                for s in suggestions:
                    if user_input == s.lower() or user_input in s.lower():
                        collected["specialty"] = s
                        state["step"] = None
                        _user_states[user_id] = state
                        matched = True
                        break
                if not matched:
                    if "all" in user_input or "available" in user_input:
                        state["step"] = None
                        _user_states[user_id] = state
                        # Fall through to specialty list
                    else:
                        reply = self._generate_reply("suggest_specialty_retry", {"suggestions": suggestions}, user_id,
                            f"Please pick one of: {', '.join(suggestions)}, or type 'all' to see all specialties.")
                        return self._reply(user_id, message, reply)

        # ── Step 1: Specialty selection (if not yet collected) ──
        if "specialty" not in collected:
            # Check if the user just mentioned one
            if entities.get("specialty"):
                collected["specialty"] = entities["specialty"]
                state["step"] = None
                _user_states[user_id] = state
            else:
                backend_to_display = self._get_specialties()
                specialties_backend = list(backend_to_display.keys())
                specialties_display = [backend_to_display[b] for b in specialties_backend]
                specialty_backend_map = {v.lower(): k for k, v in backend_to_display.items()}
                specialty_map = {str(i): s for i, s in enumerate(specialties_display, 1)}

                if state.get("step") != "specialty":
                    state["step"] = "specialty"
                    _user_states[user_id] = state
                    ctx = {"specialties": specialties_display}
                    fallback = "Which specialty do you need?\n" + "\n".join(f"{i}) {s}" for i, s in enumerate(specialties_display, 1))
                    reply = self._generate_reply("ask_specialty", ctx, user_id, fallback)
                    return self._reply(user_id, message, reply)

                # Process user's selection
                user_input = message.strip()
                if user_input in specialty_map:
                    display_name = specialty_map[user_input]
                    collected["specialty"] = specialty_backend_map.get(display_name.lower(), display_name)
                elif user_input:
                    collected["specialty"] = specialty_backend_map.get(user_input.lower(), user_input)
                else:
                    reply = self._generate_reply("ask_specialty_retry", {}, user_id,
                        "Please reply with the number or name of the specialty.")
                    return self._reply(user_id, message, reply)
                state["step"] = None
                _user_states[user_id] = state

        # ── Guard: Ensure specialty is valid before continuing ──
        if not collected.get("specialty"):
            state["step"] = "symptoms"
            _user_states[user_id] = state
            reply = self._generate_reply("ask_symptoms", {}, user_id,
                "Could you tell me your symptoms or which specialty you need? 😊")
            return self._reply(user_id, message, reply)

        # ── Handle doctor_slot_proposal responses (confirm / later / earlier / deny) ──
        if state.get("step") == "doctor_slot_proposal":
            user_input = message.strip().lower()
            day_change_keywords = ("other day", "next day", "different day", "another day",
                                   "other date", "next date", "different date", "another date",
                                   "tomorrow")
            wants_other_day = any(kw in user_input for kw in day_change_keywords)

            if entities.get("_confirm") or entities.get("confirmation") == "yes" or user_input in ("ok", "sure", "yeah", "yep", "alright", "fine", "accept"):
                # User accepted the proposed slot — skip redundant confirmation, go straight to booking
                collected["confirmed"] = True
                state["step"] = None
                _user_states[user_id] = state
                # Fall through to Step 4 (booking)
            elif wants_other_day:
                return self._handle_later_slot(user_id, message, state, skip_same_day=True)
            elif entities.get("_later") or entities.get("navigation") == "later":
                return self._handle_later_slot(user_id, message, state)
            elif entities.get("_earlier") or entities.get("navigation") == "earlier":
                return self._handle_earlier_slot(user_id, message, state)
            elif entities.get("_deny") or entities.get("confirmation") == "no":
                # User refused the proposed slot — offer alternatives instead of resetting
                return self._handle_later_slot(user_id, message, state)

        # ── Step 2: Doctor & slot proposal (urgency-aware) ──
        if "doctor_id" not in collected or "slot_time" not in collected:
            import datetime

            # ── Assess urgency from symptoms ──
            urgency = None
            if collected.get("symptoms"):
                urgency = self._assess_urgency(collected["symptoms"], entities)
                collected["triage_level"] = urgency["triage_level"]
                collected["triage_label"] = urgency["label"]
                collected["is_emergency"] = urgency["is_emergency"]
            elif entities.get("type") == "EMERGENCY" or entities.get("visit_type") == "EMERGENCY":
                collected["triage_level"] = 2
                collected["triage_label"] = "Emergent"
                collected["is_emergency"] = True

            state["step"] = "doctor_slot_proposal"
            try:
                logger.info(f"[DEBUG] Searching doctors with specialty: '{collected['specialty']}'")
                doctors = user_api.search_doctors({"user_id": user_id}, specialization=collected["specialty"])
            except Exception as e:
                logger.error(f"Doctor API error: {e}")
                reply = self._generate_reply("doctor_api_error", {"error": str(e)}, user_id,
                    "Sorry, I can't reach the doctor list right now. Please try again in a moment.")
                return self._reply(user_id, message, reply)

            if not doctors:
                # Reset specialty so user can try another
                collected.pop("specialty", None)
                state["step"] = None
                _user_states[user_id] = state
                reply = self._generate_reply("no_doctors", {"specialty": collected.get("specialty", "that specialty")}, user_id,
                    "I couldn't find any doctors for that specialty. Would you like to try a different one?")
                return self._reply(user_id, message, reply)

            # Sort: verified first, then most experience, then lowest fee
            def doctor_sort_key(d):
                return (
                    not d.get("isverifiedByAdmin", False),
                    -(d.get("yearsOfExperience") or 0),
                    d.get("consultationFee") or float('inf')
                )
            doctors_sorted = sorted(doctors, key=doctor_sort_key)

            # Find soonest slot — urgency determines slot priority
            today = datetime.date.today()
            triage = collected.get("triage_level", 5)
            is_emergency = collected.get("is_emergency", False)
            best_doctor = None
            best_slot = None

            for d in doctors_sorted:
                # Emergency/urgent (triage 1-2): search today first, grab the earliest slot
                # Urgent (triage 3): same day or next day, earliest slot
                # Less urgent (triage 4-5): skip today's first few slots to reserve them
                #   for urgent patients, prefer later times or next days
                search_days = 14
                for offset in range(0, search_days):
                    date_str = (today + datetime.timedelta(days=offset)).isoformat()
                    slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, d["id"], date_str)
                    if not slots:
                        continue

                    if is_emergency:
                        # Emergency: take the absolute first slot
                        best_doctor = d
                        best_slot = {"date": date_str, "time": slots[0]}
                        break
                    elif triage <= 3:
                        # Urgent/moderate: take the first available slot
                        best_doctor = d
                        best_slot = {"date": date_str, "time": slots[0]}
                        break
                    else:
                        # Non-urgent (triage 4-5): prefer later slots to preserve
                        # early ones for urgent patients. Skip the first 2 slots of
                        # today if more are available; on future days, take normally.
                        if offset == 0 and len(slots) > 2:
                            later_slots = slots[2:]  # skip first 2 early slots
                            best_doctor = d
                            best_slot = {"date": date_str, "time": later_slots[0]}
                            break
                        else:
                            best_doctor = d
                            best_slot = {"date": date_str, "time": slots[0]}
                            break
                if best_doctor:
                    break

            if not best_doctor or not best_slot:
                collected.pop("specialty", None)
                state["step"] = None
                _user_states[user_id] = state
                reply = self._generate_reply("no_slots", {}, user_id,
                    "Sorry, no available slots in the next 2 weeks. Would you like to try another specialty?")
                return self._reply(user_id, message, reply)

            # Store proposal
            collected["doctor_id"] = best_doctor["id"]
            collected["doctor_name"] = f"{best_doctor.get('firstName','')} {best_doctor.get('lastName','')}".strip()
            collected["date"] = best_slot["date"]
            collected["slot_time"] = best_slot["time"]
            _user_states[user_id] = state

            ctx = {
                "doctor_name": collected["doctor_name"],
                "verified": best_doctor.get("isverifiedByAdmin", False),
                "experience": best_doctor.get("yearsOfExperience", "?"),
                "fee": best_doctor.get("consultationFee", "?"),
                "date": collected["date"],
                "time": collected["slot_time"],
                "specialty": collected.get("specialty", ""),
                "triage_level": collected.get("triage_level"),
                "triage_label": collected.get("triage_label"),
                "is_emergency": collected.get("is_emergency", False),
            }

            # Build urgency info for the message
            triage_label = collected.get("triage_label")
            urgency_note = ""
            if collected.get("is_emergency"):
                urgency_note = "⚠️ Based on your symptoms, this is flagged as **urgent**. I've prioritized the earliest available slot for you.\n\n"
            elif triage_label and collected.get("triage_level", 5) <= 3:
                urgency_note = f"Based on your symptoms (severity: {triage_label}), I've prioritized an earlier slot for you.\n\n"

            fallback = (
                f"{urgency_note}"
                f"I found Dr. {collected['doctor_name']} for you! "
                f"({'Verified' if best_doctor.get('isverifiedByAdmin') else 'Not yet verified'}, "
                f"{best_doctor.get('yearsOfExperience','?')} years experience, "
                f"fee: {best_doctor.get('consultationFee','?')})\n\n"
                f"Soonest slot: {collected['date']} at {collected['slot_time']}\n\n"
                f"Would you like to book this? (yes / later / earlier)"
            )
            reply = self._generate_reply("propose_doctor", ctx, user_id, fallback)
            return self._reply(user_id, message, reply)

        # ── Step 3: Confirmation ──
        if not collected.get("confirmed"):
            if state.get("step") != "confirm":
                state["step"] = "confirm"
                _user_states[user_id] = state
                ctx = {
                    "doctor_name": collected.get("doctor_name", "the doctor"),
                    "specialty": collected.get("specialty", ""),
                    "date": collected.get("date", ""),
                    "time": collected.get("slot_time", ""),
                }
                fallback = (
                    f"Ready to book: Dr. {collected.get('doctor_name')}, "
                    f"{collected.get('specialty')}, on {collected.get('date')} at {collected.get('slot_time')}.\n\n"
                    f"Shall I confirm this? (yes/no)"
                )
                reply = self._generate_reply("confirm_booking", ctx, user_id, fallback)
                return self._reply(user_id, message, reply)

            # Handle confirmation response
            if entities.get("_deny") or entities.get("confirmation") == "no":
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state
                reply = self._generate_reply("booking_cancelled", {}, user_id,
                    "Booking cancelled. Let me know if you'd like to start over! 😊")
                return self._reply(user_id, message, reply)
            elif entities.get("_confirm") or entities.get("confirmation") == "yes":
                collected["confirmed"] = True
                _user_states[user_id] = state
            else:
                reply = self._generate_reply("confirm_retry", {}, user_id,
                    "Please confirm with 'yes' to book, or 'no' to cancel.")
                return self._reply(user_id, message, reply)

        # ── Step 4: Book appointment via API ──
        try:
            logger.info(f"Booking appointment for user {user_id}")
            date_str = collected.get("date")
            time_str = collected.get("slot_time")
            if date_str and time_str:
                scheduled_at = f"{date_str}T{time_str}:00"
            else:
                raise Exception("Missing date or time for appointment.")

            patient_profile = user_api.fetch_patient_profile({"user_id": user_id}, user_id)
            patient_uuid = patient_profile.get("id") if patient_profile else None
            if not patient_uuid:
                raise Exception("Could not fetch patient UUID.")

            # Generate doctor-facing summary from the conversation
            history = conversation_history.get_history(user_id)
            ai_summary = generate_preconsultation_summary(history, collected)

            payload = {
                "appointment": {
                    "idPatient": patient_uuid,
                    "idDoctor": collected.get("doctor_id"),
                    "scheduledAt": scheduled_at,
                    "type": collected.get("visit_type", "CONSULTATION"),
                    "status": "PENDING_DOCTOR_CONFIRMATION",
                    "triageLevel": collected.get("triage_level"),
                    "aiSummary": ai_summary,
                },
                "createdByRole": "PATIENT"
            }
            result = appointment_api.create_appointment({"user_id": user_id}, payload)
            if not result:
                raise Exception("Booking failed — no response from server.")
            if isinstance(result, dict) and result.get("error") == "slot_conflict":
                # Slot was taken — inform user and auto-propose next slot
                collected.pop("slot_time", None)
                collected.pop("date", None)
                collected.pop("confirmed", None)
                state["step"] = "doctor_slot_proposal"
                _user_states[user_id] = state
                reply = self._generate_reply("slot_conflict", {
                    "doctor_name": collected.get("doctor_name", "the doctor"),
                }, user_id,
                    "Oops! That slot was just booked by another patient. Let me find the next available time for you...")
                return self._reply(user_id, message, reply)
        except Exception as e:
            logger.error(f"Booking error: {e}")
            state = {"current_flow": None, "step": None, "collected": {}}
            _user_states[user_id] = state
            reply = self._generate_reply("booking_error", {"error": str(e)}, user_id,
                "Sorry, the booking failed due to a system error. Please try again later.")
            return self._reply(user_id, message, reply)

        # Success!
        ctx = {
            "doctor_name": collected.get("doctor_name"),
            "specialty": collected.get("specialty"),
            "date": collected.get("date"),
            "time": collected.get("slot_time"),
        }
        state = {"current_flow": None, "step": None, "collected": {}}
        _user_states[user_id] = state
        reply = self._generate_reply("booking_success", ctx, user_id,
            f"Your appointment with Dr. {ctx['doctor_name']} on {ctx['date']} at {ctx['time']} has been submitted! "
            f"It's pending doctor confirmation. 🎉")
        return self._reply(user_id, message, reply)

    def _handle_cancel_flow(self, user_id: str, message: str, state: dict, entities: dict) -> str:
        collected = state["collected"]
        step = state.get("step")

        # ── Step 0: Fetch scheduled appointments, group by doctor ──
        if step is None:
            patient_profile = user_api.fetch_patient_profile({"user_id": user_id}, user_id)
            patient_uuid = patient_profile.get("id") if patient_profile else None
            if not patient_uuid:
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state
                reply = self._generate_reply("cancel_error", {}, user_id,
                    "Sorry, I couldn't verify your identity. Please try again later.")
                return self._reply(user_id, message, reply)

            all_appointments = appointment_api.list_appointments_by_patient({"user_id": user_id, "patient_uuid": patient_uuid})
            now_str = datetime.datetime.now().isoformat()
            scheduled = [
                a for a in all_appointments
                if a.get("status") == "SCHEDULED" and (a.get("scheduledAt") or "") >= now_str
            ]

            if not scheduled:
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state
                reply = self._generate_reply("no_appointments", {}, user_id,
                    "You don't have any upcoming scheduled appointments to cancel.")
                return self._reply(user_id, message, reply)

            collected["appointments"] = scheduled

            # Resolve doctor names and group by doctor
            doctor_ids = list({a.get("idDoctor") for a in scheduled if a.get("idDoctor")})
            doctor_names = {}
            for did in doctor_ids:
                profile = user_api.fetch_doctor_profile({"user_id": user_id}, did, user_id=user_id)
                if profile:
                    name = f"{profile.get('firstName', '')} {profile.get('lastName', '')}".strip()
                    doctor_names[str(did)] = name or str(did)
                else:
                    doctor_names[str(did)] = str(did)
            collected["doctor_names"] = doctor_names

            if len(doctor_ids) == 1:
                # Only one doctor — skip doctor selection
                collected["selected_doctor_id"] = str(doctor_ids[0])
                doctor_apts = scheduled
                collected["doctor_appointments"] = doctor_apts

                if len(doctor_apts) == 1:
                    apt = doctor_apts[0]
                    collected["selected"] = apt
                    state["step"] = "confirm_cancel"
                    _user_states[user_id] = state
                    doc_name = doctor_names.get(str(apt.get("idDoctor")), "your doctor")
                    date_time = apt.get("scheduledAt", "N/A")
                    apt_type = apt.get("type", "")
                    fallback = (
                        f"You have one scheduled appointment with Dr. {doc_name}:\n"
                        f"📅 {date_time} — {apt_type}\n\n"
                        f"Would you like to cancel it? (yes/no)"
                    )
                    reply = self._generate_reply("confirm_cancel_single", {
                        "doctor_name": doc_name, "date_time": date_time, "type": apt_type
                    }, user_id, fallback)
                    return self._reply(user_id, message, reply)
                else:
                    state["step"] = "select_appointment"
                    _user_states[user_id] = state
                    doc_name = doctor_names.get(str(doctor_ids[0]), "your doctor")
                    lines = [f"Your scheduled appointments with Dr. {doc_name}:\n"]
                    for i, apt in enumerate(doctor_apts, 1):
                        date_time = apt.get("scheduledAt", "N/A")
                        apt_type = apt.get("type", "")
                        lines.append(f"  {i}. 📅 {date_time} — {apt_type}")
                    lines.append("\nWhich one would you like to cancel? (enter the number)")
                    reply = "\n".join(lines)
                    return self._reply(user_id, message, reply)
            else:
                # Multiple doctors — ask which doctor
                collected["doctor_list"] = doctor_ids
                state["step"] = "select_doctor"
                _user_states[user_id] = state
                lines = ["Which doctor's appointment would you like to cancel?\n"]
                for i, did in enumerate(doctor_ids, 1):
                    doc_name = doctor_names.get(str(did), str(did))
                    count = len([a for a in scheduled if str(a.get("idDoctor")) == str(did)])
                    lines.append(f"  {i}. Dr. {doc_name} ({count} appointment{'s' if count > 1 else ''})")
                lines.append("\nPlease enter the number.")
                reply = "\n".join(lines)
                return self._reply(user_id, message, reply)

        # ── Step 1: Select doctor ──
        if step == "select_doctor":
            doctor_list = collected.get("doctor_list", [])
            choice = message.strip()
            try:
                idx = int(choice) - 1
                if 0 <= idx < len(doctor_list):
                    selected_did = str(doctor_list[idx])
                    collected["selected_doctor_id"] = selected_did
                    doctor_apts = [a for a in collected["appointments"]
                                   if str(a.get("idDoctor")) == selected_did]
                    collected["doctor_appointments"] = doctor_apts
                    doc_name = collected["doctor_names"].get(selected_did, "the doctor")

                    if len(doctor_apts) == 1:
                        apt = doctor_apts[0]
                        collected["selected"] = apt
                        state["step"] = "confirm_cancel"
                        _user_states[user_id] = state
                        date_time = apt.get("scheduledAt", "N/A")
                        apt_type = apt.get("type", "")
                        fallback = (
                            f"You have one scheduled appointment with Dr. {doc_name}:\n"
                            f"📅 {date_time} — {apt_type}\n\n"
                            f"Confirm cancellation? (yes/no)"
                        )
                        reply = self._generate_reply("confirm_cancel_selected", {
                            "doctor_name": doc_name, "date_time": date_time, "type": apt_type
                        }, user_id, fallback)
                        return self._reply(user_id, message, reply)
                    else:
                        state["step"] = "select_appointment"
                        _user_states[user_id] = state
                        lines = [f"Your scheduled appointments with Dr. {doc_name}:\n"]
                        for i, apt in enumerate(doctor_apts, 1):
                            date_time = apt.get("scheduledAt", "N/A")
                            apt_type = apt.get("type", "")
                            lines.append(f"  {i}. 📅 {date_time} — {apt_type}")
                        lines.append("\nWhich one would you like to cancel? (enter the number)")
                        reply = "\n".join(lines)
                        return self._reply(user_id, message, reply)
                else:
                    reply = f"Please enter a number between 1 and {len(doctor_list)}."
                    return self._reply(user_id, message, reply)
            except ValueError:
                reply = f"Please enter a number between 1 and {len(doctor_list)}."
                return self._reply(user_id, message, reply)

        # ── Step 2: Select appointment from doctor's list ──
        if step == "select_appointment":
            appointments = collected.get("doctor_appointments", [])
            choice = message.strip()
            try:
                idx = int(choice) - 1
                if 0 <= idx < len(appointments):
                    apt = appointments[idx]
                    collected["selected"] = apt
                    state["step"] = "confirm_cancel"
                    _user_states[user_id] = state
                    doc_name = collected["doctor_names"].get(
                        str(apt.get("idDoctor")), "the doctor")
                    date_time = apt.get("scheduledAt", "N/A")
                    apt_type = apt.get("type", "")
                    fallback = (
                        f"You selected:\n"
                        f"📅 {date_time} with Dr. {doc_name} — {apt_type}\n\n"
                        f"Confirm cancellation? (yes/no)"
                    )
                    reply = self._generate_reply("confirm_cancel_selected", {
                        "doctor_name": doc_name, "date_time": date_time, "type": apt_type
                    }, user_id, fallback)
                    return self._reply(user_id, message, reply)
                else:
                    reply = f"Please enter a number between 1 and {len(appointments)}."
                    return self._reply(user_id, message, reply)
            except ValueError:
                reply = f"Please enter a number between 1 and {len(appointments)}."
                return self._reply(user_id, message, reply)

        # ── Step 3: Confirm cancellation ──
        if step == "confirm_cancel":
            if entities.get("_confirm") or message.strip().lower() in ("yes", "y", "confirm"):
                apt = collected.get("selected")
                apt_id = apt.get("idAp") or apt.get("id") if apt else None
                if not apt_id:
                    state = {"current_flow": None, "step": None, "collected": {}}
                    _user_states[user_id] = state
                    reply = "Sorry, something went wrong. Please try again."
                    return self._reply(user_id, message, reply)

                result = appointment_api.cancel_appointment({"user_id": user_id}, apt_id)
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state

                if result:
                    date_time = apt.get("scheduledAt", "")
                    ctx = {"date_time": date_time}
                    fallback = (
                        f"✅ Your cancellation request has been submitted for the appointment on {date_time}.\n"
                        f"The doctor will be notified and needs to confirm the cancellation."
                    )
                    reply = self._generate_reply("cancel_success", ctx, user_id, fallback)
                else:
                    reply = self._generate_reply("cancel_error", {}, user_id,
                        "Sorry, the cancellation request failed. Please try again or contact the front desk.")
                return self._reply(user_id, message, reply)

            elif entities.get("_deny") or message.strip().lower() in ("no", "n"):
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state
                reply = self._generate_reply("cancel_aborted", {}, user_id,
                    "No problem! Your appointment stays as is. 😊")
                return self._reply(user_id, message, reply)
            else:
                reply = "Please confirm with yes or no."
                return self._reply(user_id, message, reply)

        # Shouldn't reach here — reset
        state = {"current_flow": None, "step": None, "collected": {}}
        _user_states[user_id] = state
        reply = "Something went wrong. Let's start over — how can I help you?"
        return self._reply(user_id, message, reply)

    # =====================
    # RESCHEDULE FLOW
    # =====================
    def _handle_reschedule_flow(self, user_id: str, message: str, state: dict, entities: dict) -> str:
        collected = state["collected"]
        step = state.get("step")

        # ── Step 0: Fetch scheduled appointments, group by doctor (same as cancel) ──
        if step is None:
            patient_profile = user_api.fetch_patient_profile({"user_id": user_id}, user_id)
            patient_uuid = patient_profile.get("id") if patient_profile else None
            if not patient_uuid:
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state
                reply = "Sorry, I couldn't verify your identity. Please try again later."
                return self._reply(user_id, message, reply)

            all_appointments = appointment_api.list_appointments_by_patient({"user_id": user_id, "patient_uuid": patient_uuid})
            now_str = datetime.datetime.now().isoformat()
            scheduled = [
                a for a in all_appointments
                if a.get("status") == "SCHEDULED" and (a.get("scheduledAt") or "") >= now_str
            ]

            if not scheduled:
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state
                reply = "You don't have any upcoming scheduled appointments to reschedule."
                return self._reply(user_id, message, reply)

            collected["appointments"] = scheduled

            # Resolve doctor names
            doctor_ids = list({a.get("idDoctor") for a in scheduled if a.get("idDoctor")})
            doctor_names = {}
            for did in doctor_ids:
                profile = user_api.fetch_doctor_profile({"user_id": user_id}, did, user_id=user_id)
                if profile:
                    name = f"{profile.get('firstName', '')} {profile.get('lastName', '')}".strip()
                    doctor_names[str(did)] = name or str(did)
                else:
                    doctor_names[str(did)] = str(did)
            collected["doctor_names"] = doctor_names

            if len(doctor_ids) == 1:
                collected["selected_doctor_id"] = str(doctor_ids[0])
                doctor_apts = scheduled
                collected["doctor_appointments"] = doctor_apts

                if len(doctor_apts) == 1:
                    apt = doctor_apts[0]
                    collected["selected"] = apt
                    state["step"] = "ask_reason"
                    _user_states[user_id] = state
                    doc_name = doctor_names.get(str(apt.get("idDoctor")), "your doctor")
                    date_time = apt.get("scheduledAt", "N/A")
                    apt_type = apt.get("type", "")
                    reply = (
                        f"You have one scheduled appointment with Dr. {doc_name}:\n"
                        f"📅 {date_time} — {apt_type}\n\n"
                        f"Why do you want to reschedule? (same doctor, different time)\n"
                        f"  1. My symptoms got worse or changed\n"
                        f"  2. Schedule conflict\n"
                        f"  3. Other reason"
                    )
                    return self._reply(user_id, message, reply)
                else:
                    state["step"] = "select_appointment"
                    _user_states[user_id] = state
                    doc_name = doctor_names.get(str(doctor_ids[0]), "your doctor")
                    lines = [f"Your scheduled appointments with Dr. {doc_name}:\n"]
                    for i, apt in enumerate(doctor_apts, 1):
                        date_time = apt.get("scheduledAt", "N/A")
                        apt_type = apt.get("type", "")
                        lines.append(f"  {i}. 📅 {date_time} — {apt_type}")
                    lines.append("\nWhich one would you like to reschedule? (enter the number)")
                    reply = "\n".join(lines)
                    return self._reply(user_id, message, reply)
            else:
                collected["doctor_list"] = doctor_ids
                state["step"] = "select_doctor"
                _user_states[user_id] = state
                lines = ["Which doctor's appointment would you like to reschedule?\n"]
                for i, did in enumerate(doctor_ids, 1):
                    doc_name = doctor_names.get(str(did), str(did))
                    count = len([a for a in scheduled if str(a.get("idDoctor")) == str(did)])
                    lines.append(f"  {i}. Dr. {doc_name} ({count} appointment{'s' if count > 1 else ''})")
                lines.append("\nPlease enter the number.")
                reply = "\n".join(lines)
                return self._reply(user_id, message, reply)

        # ── Step 1: Select doctor ──
        if step == "select_doctor":
            doctor_list = collected.get("doctor_list", [])
            choice = message.strip()
            try:
                idx = int(choice) - 1
                if 0 <= idx < len(doctor_list):
                    selected_did = str(doctor_list[idx])
                    collected["selected_doctor_id"] = selected_did
                    doctor_apts = [a for a in collected["appointments"]
                                   if str(a.get("idDoctor")) == selected_did]
                    collected["doctor_appointments"] = doctor_apts
                    doc_name = collected["doctor_names"].get(selected_did, "the doctor")

                    if len(doctor_apts) == 1:
                        apt = doctor_apts[0]
                        collected["selected"] = apt
                        state["step"] = "ask_reason"
                        _user_states[user_id] = state
                        date_time = apt.get("scheduledAt", "N/A")
                        apt_type = apt.get("type", "")
                        reply = (
                            f"You have one scheduled appointment with Dr. {doc_name}:\n"
                            f"📅 {date_time} — {apt_type}\n\n"
                            f"Why do you want to reschedule? (same doctor, different time)\n"
                            f"  1. My symptoms got worse or changed\n"
                            f"  2. Schedule conflict\n"
                            f"  3. Other reason"
                        )
                        return self._reply(user_id, message, reply)
                    else:
                        state["step"] = "select_appointment"
                        _user_states[user_id] = state
                        lines = [f"Your scheduled appointments with Dr. {doc_name}:\n"]
                        for i, apt in enumerate(doctor_apts, 1):
                            date_time = apt.get("scheduledAt", "N/A")
                            apt_type = apt.get("type", "")
                            lines.append(f"  {i}. 📅 {date_time} — {apt_type}")
                        lines.append("\nWhich one would you like to reschedule? (enter the number)")
                        reply = "\n".join(lines)
                        return self._reply(user_id, message, reply)
                else:
                    reply = f"Please enter a number between 1 and {len(doctor_list)}."
                    return self._reply(user_id, message, reply)
            except ValueError:
                reply = f"Please enter a number between 1 and {len(doctor_list)}."
                return self._reply(user_id, message, reply)

        # ── Step 2: Select appointment ──
        if step == "select_appointment":
            appointments = collected.get("doctor_appointments", [])
            choice = message.strip()
            try:
                idx = int(choice) - 1
                if 0 <= idx < len(appointments):
                    apt = appointments[idx]
                    collected["selected"] = apt
                    state["step"] = "ask_reason"
                    _user_states[user_id] = state
                    doc_name = collected["doctor_names"].get(
                        str(apt.get("idDoctor")), "the doctor")
                    date_time = apt.get("scheduledAt", "N/A")
                    apt_type = apt.get("type", "")
                    reply = (
                        f"You selected:\n"
                        f"📅 {date_time} with Dr. {doc_name} — {apt_type}\n\n"
                        f"Why do you want to reschedule? (same doctor, different time)\n"
                        f"  1. My symptoms got worse or changed\n"
                        f"  2. Schedule conflict\n"
                        f"  3. Other reason"
                    )
                    return self._reply(user_id, message, reply)
                else:
                    reply = f"Please enter a number between 1 and {len(appointments)}."
                    return self._reply(user_id, message, reply)
            except ValueError:
                reply = f"Please enter a number between 1 and {len(appointments)}."
                return self._reply(user_id, message, reply)

        # ── Step 3: Ask reason for rescheduling ──
        if step == "ask_reason":
            user_input = message.strip().lower()
            if user_input in ("1", "symptoms", "worse", "worsened", "changed"):
                collected["reschedule_reason"] = "symptoms_worsened"
                state["step"] = "collect_new_symptoms"
                _user_states[user_id] = state
                reply = "I'm sorry to hear that. Could you describe your new or worsened symptoms?"
                return self._reply(user_id, message, reply)
            elif user_input in ("2", "schedule", "conflict", "busy", "schedule conflict"):
                collected["reschedule_reason"] = "schedule_conflict"
                collected["reason_text"] = "Schedule conflict"
                state["step"] = "propose_slot"
                _user_states[user_id] = state
                # Fall through to slot proposal
            elif user_input in ("3", "other"):
                collected["reschedule_reason"] = "other"
                state["step"] = "collect_other_reason"
                _user_states[user_id] = state
                reply = "Could you briefly describe the reason for rescheduling?"
                return self._reply(user_id, message, reply)
            else:
                # Try to interpret free text as a reason
                symptom_keywords = ["worse", "pain", "symptom", "hurt", "fever", "bleed", "dizz", "nause"]
                schedule_keywords = ["busy", "work", "travel", "conflict", "can't make", "not available", "unavailable"]
                if any(kw in user_input for kw in symptom_keywords):
                    collected["reschedule_reason"] = "symptoms_worsened"
                    state["step"] = "collect_new_symptoms"
                    _user_states[user_id] = state
                    reply = "I'm sorry to hear that. Could you describe your new or worsened symptoms?"
                    return self._reply(user_id, message, reply)
                elif any(kw in user_input for kw in schedule_keywords):
                    collected["reschedule_reason"] = "schedule_conflict"
                    collected["reason_text"] = message.strip()
                    state["step"] = "propose_slot"
                    _user_states[user_id] = state
                else:
                    collected["reschedule_reason"] = "other"
                    collected["reason_text"] = message.strip()
                    state["step"] = "propose_slot"
                    _user_states[user_id] = state

        # ── Step 3b: Collect new symptoms ──
        if step == "collect_new_symptoms":
            if message.strip():
                collected["new_symptoms"] = message.strip()
                collected["reason_text"] = f"Symptoms worsened: {message.strip()}"
                state["step"] = "propose_slot"
                _user_states[user_id] = state
            else:
                reply = "Please describe your new or worsened symptoms."
                return self._reply(user_id, message, reply)

        # ── Step 3c: Collect other reason ──
        if step == "collect_other_reason":
            if message.strip():
                collected["reason_text"] = message.strip()
                state["step"] = "propose_slot"
                _user_states[user_id] = state
            else:
                reply = "Please describe the reason for rescheduling."
                return self._reply(user_id, message, reply)

        # ── Step 4: Propose new slot ──
        if step == "propose_slot" or (step in ("ask_reason", "collect_new_symptoms", "collect_other_reason")
                                       and state.get("step") == "propose_slot"):
            import datetime as dt
            apt = collected.get("selected", {})
            doctor_id = apt.get("idDoctor") or collected.get("selected_doctor_id")
            doc_name = collected["doctor_names"].get(str(doctor_id), "the doctor")

            today = dt.date.today()
            best_slot = None
            for offset in range(0, 14):
                date_str = (today + dt.timedelta(days=offset)).isoformat()
                slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, doctor_id, date_str)
                if slots:
                    best_slot = {"date": date_str, "time": slots[0]}
                    break

            if not best_slot:
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state
                reply = f"Sorry, Dr. {doc_name} has no available slots in the next 2 weeks. Please contact the front desk."
                return self._reply(user_id, message, reply)

            collected["new_date"] = best_slot["date"]
            collected["new_time"] = best_slot["time"]
            collected["doctor_id_for_slots"] = str(doctor_id)
            state["step"] = "slot_proposal"
            _user_states[user_id] = state

            reply = (
                f"The soonest available slot with Dr. {doc_name}:\n"
                f"📅 {best_slot['date']} at {best_slot['time']}\n\n"
                f"Would you like this time? (yes / later / earlier / other day)"
            )
            return self._reply(user_id, message, reply)

        # ── Step 5: Handle slot navigation (yes/later/earlier) ──
        if step == "slot_proposal":
            user_input = message.strip().lower()
            # Detect "other day" / "next day" / "different day" → skip to next day
            day_change_keywords = ("other day", "next day", "different day", "another day",
                                   "other date", "next date", "different date", "another date",
                                   "tomorrow")
            wants_other_day = any(kw in user_input for kw in day_change_keywords)

            if entities.get("_confirm") or entities.get("confirmation") == "yes" or user_input in ("ok", "sure", "yeah", "yep", "alright", "fine", "accept"):
                state["step"] = "confirm_reschedule"
                step = "confirm_reschedule"
                _user_states[user_id] = state
                # Fall through to confirmation
            elif wants_other_day:
                return self._handle_reschedule_later_slot(user_id, message, state, skip_same_day=True)
            elif entities.get("_later") or entities.get("navigation") == "later":
                return self._handle_reschedule_later_slot(user_id, message, state)
            elif entities.get("_earlier") or entities.get("navigation") == "earlier":
                return self._handle_reschedule_earlier_slot(user_id, message, state)
            elif entities.get("_deny") or entities.get("confirmation") == "no":
                return self._handle_reschedule_later_slot(user_id, message, state)
            else:
                reply = "Please reply with yes, later, earlier, or 'other day' for a different date."
                return self._reply(user_id, message, reply)

        # ── Step 6: Confirm reschedule ──
        if step == "confirm_reschedule":
            apt = collected.get("selected", {})
            doc_name = collected["doctor_names"].get(str(apt.get("idDoctor")), "the doctor")
            original_time = apt.get("scheduledAt", "N/A")
            new_date = collected.get("new_date", "")
            new_time = collected.get("new_time", "")
            reason_text = collected.get("reason_text", "Not specified")

            if entities.get("_confirm") or message.strip().lower() in ("yes", "y", "confirm"):
                # Build updated aiSummary
                previous_summary = apt.get("aiSummary", "")
                new_symptoms = collected.get("new_symptoms", "")
                updated_summary = generate_reschedule_summary(
                    previous_summary, reason_text, new_symptoms,
                    original_time, new_date, new_time
                )

                # Call the postpone API
                apt_id = apt.get("idAp") or apt.get("id")
                if not apt_id:
                    state = {"current_flow": None, "step": None, "collected": {}}
                    _user_states[user_id] = state
                    reply = "Sorry, something went wrong. Please try again."
                    return self._reply(user_id, message, reply)

                new_scheduled_at = f"{new_date}T{new_time}:00"
                result = appointment_api.postpone_appointment(
                    {"user_id": user_id}, apt_id, new_scheduled_at,
                    reason=reason_text, updated_ai_summary=updated_summary
                )

                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state

                if result:
                    reply = (
                        f"✅ Your reschedule request has been submitted!\n"
                        f"📅 {original_time} → {new_date} at {new_time}\n"
                        f"Reason: {reason_text}\n\n"
                        f"Dr. {doc_name} will be notified and needs to confirm the new time."
                    )
                else:
                    reply = "Sorry, the reschedule request failed. Please try again or contact the front desk."
                return self._reply(user_id, message, reply)

            elif entities.get("_deny") or message.strip().lower() in ("no", "n"):
                state = {"current_flow": None, "step": None, "collected": {}}
                _user_states[user_id] = state
                reply = "No problem! Your appointment stays as is. 😊"
                return self._reply(user_id, message, reply)
            else:
                reply = (
                    f"Reschedule from {original_time} → {new_date} at {new_time}?\n"
                    f"Reason: {reason_text}\n\n"
                    f"Confirm? (yes/no)"
                )
                return self._reply(user_id, message, reply)

        # Shouldn't reach here — reset
        state = {"current_flow": None, "step": None, "collected": {}}
        _user_states[user_id] = state
        reply = "Something went wrong. Let's start over — how can I help you?"
        return self._reply(user_id, message, reply)

    def _handle_reschedule_later_slot(self, user_id: str, message: str, state: dict, skip_same_day: bool = False) -> str:
        """Move to the next available later slot for rescheduling."""
        import datetime
        collected = state["collected"]
        cur_date_str = collected["new_date"]
        cur_time = collected["new_time"]
        doctor_id = collected.get("doctor_id_for_slots")
        cur_date = datetime.datetime.strptime(cur_date_str, "%Y-%m-%d").date()
        doc_name = collected["doctor_names"].get(str(doctor_id), "the doctor")

        # Check remaining slots on the SAME day (unless patient asked for a different day)
        if not skip_same_day:
            same_day_slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, doctor_id, cur_date_str)
            later_slots = [s for s in same_day_slots if s > cur_time]
            if later_slots:
                collected["new_date"] = cur_date_str
                collected["new_time"] = later_slots[0]
                _user_states[user_id] = state
                reply = f"How about {cur_date_str} at {later_slots[0]} with Dr. {doc_name}? (yes/later/earlier/other day)"
                return self._reply(user_id, message, reply)

        # Check future days
        for offset in range(1, 15):
            date_str = (cur_date + datetime.timedelta(days=offset)).isoformat()
            slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, doctor_id, date_str)
            if slots:
                collected["new_date"] = date_str
                collected["new_time"] = slots[0]
                _user_states[user_id] = state
                reply = f"Next available with Dr. {doc_name}: {date_str} at {slots[0]}. Accept? (yes/later/earlier/other day)"
                return self._reply(user_id, message, reply)

        state = {"current_flow": None, "step": None, "collected": {}}
        _user_states[user_id] = state
        reply = f"Sorry, Dr. {doc_name} has no later slots in the next 2 weeks. Please contact the front desk."
        return self._reply(user_id, message, reply)

    def _handle_reschedule_earlier_slot(self, user_id: str, message: str, state: dict) -> str:
        """Move to the previous available earlier slot for rescheduling."""
        import datetime
        collected = state["collected"]
        cur_date_str = collected["new_date"]
        cur_time = collected["new_time"]
        doctor_id = collected.get("doctor_id_for_slots")
        cur_date = datetime.datetime.strptime(cur_date_str, "%Y-%m-%d").date()
        today = datetime.date.today()
        doc_name = collected["doctor_names"].get(str(doctor_id), "the doctor")

        # Check earlier slots on the SAME day
        same_day_slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, doctor_id, cur_date_str)
        earlier_slots = [s for s in same_day_slots if s < cur_time]
        if earlier_slots:
            collected["new_date"] = cur_date_str
            collected["new_time"] = earlier_slots[-1]
            _user_states[user_id] = state
            reply = f"How about {cur_date_str} at {earlier_slots[-1]} with Dr. {doc_name}? (yes/later/earlier/other day)"
            return self._reply(user_id, message, reply)

        # Check earlier days
        for offset in range(1, 15):
            check_date = cur_date - datetime.timedelta(days=offset)
            if check_date < today:
                break
            date_str = check_date.isoformat()
            slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, doctor_id, date_str)
            if slots:
                collected["new_date"] = date_str
                collected["new_time"] = slots[-1]
                _user_states[user_id] = state
                reply = f"How about {date_str} at {slots[-1]} with Dr. {doc_name}? (yes/later/earlier/other day)"
                return self._reply(user_id, message, reply)

        reply = f"Sorry, Dr. {doc_name} has no earlier slots available. Would you like a later time instead?"
        return self._reply(user_id, message, reply)

    def _suggest_specialties(self, symptoms_text: str) -> list:
        """Suggest specialties based on symptoms using the mapping table."""
        user_symptoms = [s.strip().lower() for s in symptoms_text.replace("/", ",").split(",")]
        suggested = []
        for us in user_symptoms:
            for key, specs in self.SYMPTOM_SPECIALTY_MAP.items():
                if key in us:
                    suggested.extend(specs)
        return list(dict.fromkeys(suggested))

    def _assess_urgency(self, symptoms_text: str, entities: dict = None) -> dict:
        """
        Assess patient urgency from symptoms. Returns:
          {
            "triage_level": 1-5 (1 = most urgent),
            "label": "Resuscitation" | "Emergent" | "Urgent" | "Less urgent" | "Non-urgent",
            "matched_symptoms": [...],
            "is_emergency": bool
          }
        """
        TRIAGE_LABELS = {
            1: "Resuscitation",
            2: "Emergent",
            3: "Urgent",
            4: "Less urgent",
            5: "Non-urgent",
        }

        # Check if user explicitly said "emergency" / "urgent"
        explicit_emergency = False
        if entities and entities.get("type") == "EMERGENCY":
            explicit_emergency = True
        if entities and entities.get("visit_type") == "EMERGENCY":
            explicit_emergency = True

        user_symptoms = [s.strip().lower() for s in symptoms_text.replace("/", ",").split(",")]
        matched = []
        best_level = 5  # default: non-urgent

        for us in user_symptoms:
            for symptom, level in self.SYMPTOM_SEVERITY.items():
                if symptom in us:
                    matched.append({"symptom": symptom, "triage_level": level})
                    if level < best_level:
                        best_level = level

        # Explicit emergency bumps to at least triage 2
        if explicit_emergency and best_level > 2:
            best_level = 2

        # Multiple moderate symptoms escalate by 1 level
        if len(matched) >= 3 and best_level > 1:
            best_level = max(1, best_level - 1)

        return {
            "triage_level": best_level,
            "label": TRIAGE_LABELS[best_level],
            "matched_symptoms": matched,
            "is_emergency": best_level <= 2,
        }

    def _handle_later_slot(self, user_id: str, message: str, state: dict, skip_same_day: bool = False) -> str:
        """Move to the next available later slot (same day first, then future days)."""
        import datetime
        collected = state["collected"]
        cur_date_str = collected["date"]
        cur_time = collected["slot_time"]
        cur_date = datetime.datetime.strptime(cur_date_str, "%Y-%m-%d").date()

        # First: check remaining slots on the SAME day (unless patient asked for a different day)
        if not skip_same_day:
            same_day_slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, collected["doctor_id"], cur_date_str)
            later_slots = [s for s in same_day_slots if s > cur_time]
            if later_slots:
                collected["date"] = cur_date_str
                collected["slot_time"] = later_slots[0]
                _user_states[user_id] = state
                ctx = {"doctor_name": collected["doctor_name"], "date": cur_date_str, "time": later_slots[0]}
                fallback = f"How about Dr. {collected['doctor_name']} on {cur_date_str} at {later_slots[0]} instead? (yes/later/earlier/other day)"
            reply = self._generate_reply("propose_later_slot", ctx, user_id, fallback)
            return self._reply(user_id, message, reply)

        # Then: check future days
        for offset in range(1, 15):
            date_str = (cur_date + datetime.timedelta(days=offset)).isoformat()
            slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, collected["doctor_id"], date_str)
            if slots:
                collected["date"] = date_str
                collected["slot_time"] = slots[0]
                _user_states[user_id] = state
                ctx = {"doctor_name": collected["doctor_name"], "date": date_str, "time": slots[0]}
                fallback = f"Next available: Dr. {collected['doctor_name']} on {date_str} at {slots[0]}. Accept? (yes/later/earlier)"
                reply = self._generate_reply("propose_later_slot", ctx, user_id, fallback)
                return self._reply(user_id, message, reply)

        # No later slots found — offer to try a different doctor/specialty
        collected.pop("doctor_id", None)
        collected.pop("doctor_name", None)
        collected.pop("slot_time", None)
        collected.pop("date", None)
        state["step"] = None
        _user_states[user_id] = state
        reply = self._generate_reply("no_later_slots", {"specialty": collected.get("specialty", "")}, user_id,
            "Sorry, no later slots available in the next 2 weeks. Would you like to try a different doctor or specialty?")
        return self._reply(user_id, message, reply)

    def _handle_earlier_slot(self, user_id: str, message: str, state: dict) -> str:
        """Move to the previous available earlier slot (same day first, then past days)."""
        import datetime
        collected = state["collected"]
        cur_date_str = collected["date"]
        cur_time = collected["slot_time"]
        cur_date = datetime.datetime.strptime(cur_date_str, "%Y-%m-%d").date()
        today = datetime.date.today()

        # First: check earlier slots on the SAME day (before current time)
        same_day_slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, collected["doctor_id"], cur_date_str)
        earlier_slots = [s for s in same_day_slots if s < cur_time]
        if earlier_slots:
            collected["date"] = cur_date_str
            collected["slot_time"] = earlier_slots[-1]  # latest of the earlier slots
            _user_states[user_id] = state
            ctx = {"doctor_name": collected["doctor_name"], "date": cur_date_str, "time": earlier_slots[-1]}
            fallback = f"How about Dr. {collected['doctor_name']} on {cur_date_str} at {earlier_slots[-1]} instead? (yes/later/earlier)"
            reply = self._generate_reply("propose_earlier_slot", ctx, user_id, fallback)
            return self._reply(user_id, message, reply)

        # Then: check past days (down to today)
        for offset in range(1, 15):
            check_date = cur_date - datetime.timedelta(days=offset)
            if check_date < today:
                break
            date_str = check_date.isoformat()
            slots = appointment_api.list_slots_for_doctor({"user_id": user_id}, collected["doctor_id"], date_str)
            if slots:
                collected["date"] = date_str
                collected["slot_time"] = slots[-1]  # latest slot on the earlier day
                _user_states[user_id] = state
                ctx = {"doctor_name": collected["doctor_name"], "date": date_str, "time": slots[-1]}
                fallback = f"Earlier slot: Dr. {collected['doctor_name']} on {date_str} at {slots[-1]}. Accept? (yes/later/earlier)"
                reply = self._generate_reply("propose_earlier_slot", ctx, user_id, fallback)
                return self._reply(user_id, message, reply)
        reply = self._generate_reply("no_earlier_slots", {}, user_id,
            "Sorry, no earlier slots available.")
        return self._reply(user_id, message, reply)
