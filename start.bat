@echo off
echo ==========================================
echo Starting MedFlow AI Risk Scoring Service
echo ==========================================
echo Checking if model exists...

if not exist "model.pkl" (
    echo Model not found! Training a new scikit-learn model...
    python train_model.py
    if %errorlevel% neq 0 (
        echo Error training model.
        pause
        exit /b %errorlevel%
    )
) else (
    echo Model found.
)

echo Starting Flask Server on Port 5000...
python app.py
pause
