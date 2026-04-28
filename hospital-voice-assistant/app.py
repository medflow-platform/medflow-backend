from dotenv import load_dotenv
load_dotenv()

from fastapi import FastAPI, UploadFile, File, Header
from fastapi.responses import JSONResponse
from fastapi.middleware.cors import CORSMiddleware
from services.transcription import transcribe_audio
import logging

logger = logging.getLogger("hospital-assistant.api")

app = FastAPI()
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

ALLOWED_AUDIO_PREFIXES = (
    "audio/webm", "audio/wav", "audio/mpeg", "audio/mp3",
    "audio/mp4", "audio/ogg", "audio/flac", "audio/x-wav",
    "video/webm",
)
MAX_AUDIO_SIZE = 25 * 1024 * 1024  # 25 MB


@app.post("/hospital/voice")
async def hospital_voice(
    audio: UploadFile = File(...),
    x_user_id: str = Header("hospital-user", alias="X-User-Id"),
):
    """
    Voice-to-text endpoint for the Hospital Assistant chatbot.
    Accepts audio (webm/wav/mp3/ogg), transcribes via Groq Whisper,
    and returns { transcription } only.
    The transcription is then fed into the existing hospital chat LLM pipeline
    by the frontend (ChatService -> /hospital-api/chat).
    """
    try:
        content_type = audio.content_type or ""
        logger.info(f"[HospitalVoice] Received audio: type={content_type}, filename={audio.filename}")

        if not any(content_type.startswith(prefix) for prefix in ALLOWED_AUDIO_PREFIXES):
            logger.warning(f"Rejected audio type: {content_type}")
            return JSONResponse(
                status_code=415,
                content={"error": f"Unsupported audio format: {content_type}. Use webm, wav, mp3, ogg, or flac."}
            )

        audio_bytes = await audio.read()
        logger.info(f"[HospitalVoice] Audio size: {len(audio_bytes)} bytes")

        if len(audio_bytes) > MAX_AUDIO_SIZE:
            return JSONResponse(status_code=413, content={"error": "Audio file too large. Maximum 25 MB."})
        if len(audio_bytes) == 0:
            return JSONResponse(status_code=400, content={"error": "Empty audio file."})

        try:
            transcription = transcribe_audio(audio_bytes, filename=audio.filename or "audio.webm")
        except Exception as e:
            logger.error(f"Transcription error: {e}", exc_info=True)
            return JSONResponse(status_code=502, content={"error": "Failed to transcribe audio. Please try again."})

        if not transcription or not transcription.strip():
            return JSONResponse(status_code=422, content={"error": "Could not understand the audio. Please try again."})

        logger.info(f"[HospitalVoice] user={x_user_id}, transcription='{transcription}'")

        # Only return transcription — the LLM response is handled by ChatService on /hospital-api/chat
        return {"transcription": transcription}

    except Exception as e:
        logger.error(f"[HospitalVoice] Unexpected error: {e}", exc_info=True)
        return JSONResponse(status_code=500, content={"error": "Internal server error processing voice message."})
