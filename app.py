from flask import Flask, request, jsonify
import pickle
import os
import pandas as pd

app = Flask(__name__)

# Load model globally
model_path = os.path.join(os.path.dirname(__file__), 'model.pkl')
model = None

try:
    with open(model_path, 'rb') as f:
        model = pickle.load(f)
    print(f"Model loaded successfully from {model_path}")
except Exception as e:
    print(f"Error loading model: {e}. Ensure you have run train_model.py first.")

@app.route('/predict', methods=['POST'])
def predict_risk():
    if model is None:
        return jsonify({'error': 'Risk model not loaded. Internal error.'}), 500
        
    try:
        data = request.json
        
        # Extract features
        age = float(data.get('age', 30))
        bmi = float(data.get('bmi', 22.0))
        smoker = int(data.get('smoker', 0)) # 1 for True, 0 for False
        medical_history_score = float(data.get('medicalHistoryScore', 0.8))
        pre_existing_conditions = int(data.get('preExistingConditions', 0))
        
        # Create DataFrame for prediction as the model expects feature names
        input_df = pd.DataFrame([{
            'age': age,
            'bmi': bmi,
            'smoker': smoker,
            'medical_history_score': medical_history_score,
            'pre_existing_conditions': pre_existing_conditions
        }])
        
        # Predict
        predicted_risk = float(model.predict(input_df)[0])
        
        # Bound score between 0 and 100
        risk_score = max(0.0, min(100.0, predicted_risk))
        
        # Determine suggested premium modifier logic
        # Baseline premium modifier is 1.0. For every 10 points of risk over 30, add 5% to premium
        modifier = 1.0
        if risk_score > 30.0:
            extra_risk = risk_score - 30.0
            modifier += (extra_risk / 10.0) * 0.05
            
        # Maximum premium penalty capped at +100% (2.0)
        modifier = min(2.0, modifier)
        
        return jsonify({
            'riskScore': round(risk_score, 2),
            'suggestedPremiumModifier': round(modifier, 4)
        })
        
    except Exception as e:
        return jsonify({'error': str(e)}), 400

@app.route('/health', methods=['GET'])
def health_check():
    return jsonify({'status': 'up', 'model_loaded': model is not None})

if __name__ == '__main__':
    print("Starting Flask Risk Scoring API on port 5000...")
    app.run(host='0.0.0.0', port=5000)
