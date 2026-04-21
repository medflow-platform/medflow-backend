import pandas as pd
import numpy as np
from sklearn.ensemble import RandomForestRegressor
from sklearn.model_selection import train_test_split
from sklearn.metrics import mean_squared_error
import pickle
import os

def generate_mock_data(n_samples=1000):
    np.random.seed(42)
    
    # 1. Generate features
    age = np.random.randint(18, 90, n_samples)
    bmi = np.random.uniform(15.0, 45.0, n_samples)
    smoker = np.random.choice([0, 1], n_samples, p=[0.8, 0.2])
    medical_history_score = np.random.uniform(0.0, 1.0, n_samples)
    pre_existing_conditions = np.random.randint(0, 5, n_samples)
    
    # 2. Base risk score logic (the model will learn this pattern)
    # Start with base score 20
    risk = np.full(n_samples, 20.0)
    
    # Age factor: older = higher risk
    risk += (age - 18) * 0.4
    
    # BMI factor: outside healthy range = higher risk
    risk += np.abs(bmi - 22) * 1.2
    
    # Smoker penalty
    risk += smoker * 15.0
    
    # Medical history factor (lower score = higher risk, closer to 0)
    risk += (1.0 - medical_history_score) * 10.0
    
    # Pre-existing conditions
    risk += pre_existing_conditions * 5.0
    
    # Add some random noise to simulate real-world data variance
    noise = np.random.normal(0, 3, n_samples)
    risk += noise
    
    # Process risk bounds (0 to 100 max)
    risk = np.clip(risk, 0.0, 100.0)
    
    df = pd.DataFrame({
        'age': age,
        'bmi': bmi,
        'smoker': smoker,
        'medical_history_score': medical_history_score,
        'pre_existing_conditions': pre_existing_conditions,
        'risk_score': risk
    })
    
    return df

def train_and_save_model():
    print("Generating synthetic healthcare dataset...")
    df = generate_mock_data(2000)
    
    X = df[['age', 'bmi', 'smoker', 'medical_history_score', 'pre_existing_conditions']]
    y = df['risk_score']
    
    X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)
    
    print("Training Random Forest Regressor...")
    model = RandomForestRegressor(n_estimators=100, random_state=42)
    model.fit(X_train, y_train)
    
    predictions = model.predict(X_test)
    mse = mean_squared_error(y_test, predictions)
    print(f"Model trained! Mean Squared Error on test set: {mse:.2f}")
    
    # Ensure current dir is where the script is
    os.chdir(os.path.dirname(os.path.abspath(__file__)))
    
    model_filename = 'model.pkl'
    with open(model_filename, 'wb') as f:
        pickle.dump(model, f)
        
    print(f"Model saved successfully to '{model_filename}'")
    
if __name__ == '__main__':
    train_and_save_model()
