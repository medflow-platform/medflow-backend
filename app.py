from flask import Flask, request, jsonify
try:
    from flask_cors import CORS
except ImportError:
    from flask import Flask
    class CORS:
        def __init__(self, app=None, **kwargs):
            pass
        @staticmethod
        def after_request(response):
            response.headers.add('Access-Control-Allow-Origin', '*')
            response.headers.add('Access-Control-Allow-Headers', 'Content-Type,Authorization')
            response.headers.add('Access-Control-Allow-Methods', 'GET,PUT,POST,DELETE,OPTIONS')
            return response

import pickle
import os
import pandas as pd

app = Flask(__name__)
CORS(app)

# Load model globally
model_path = os.path.join(os.path.dirname(__file__), 'model.pkl')
model = None

try:
    with open(model_path, 'rb') as f:
        model = pickle.load(f)
    print(f"Model loaded successfully from {model_path}")
except Exception as e:
    print(f"Error loading model: {e}. Trying to retrain...")
    # Try to retrain the model
    try:
        import numpy as np
        from sklearn.ensemble import RandomForestRegressor

        np.random.seed(42)
        n_samples = 1000
        age = np.random.randint(18, 90, n_samples)
        bmi = np.random.uniform(15.0, 45.0, n_samples)
        smoker = np.random.choice([0, 1], n_samples, p=[0.8, 0.2])
        medical_history_score = np.random.uniform(0.0, 1.0, n_samples)
        pre_existing_conditions = np.random.randint(0, 5, n_samples)

        risk = np.full(n_samples, 20.0)
        risk += (age - 18) * 0.4
        risk += np.abs(bmi - 22) * 1.2
        risk += smoker * 15.0
        risk += (1.0 - medical_history_score) * 10.0
        risk += pre_existing_conditions * 5.0
        noise = np.random.normal(0, 3, n_samples)
        risk += noise
        risk = np.clip(risk, 0.0, 100.0)

        df = pd.DataFrame({
            'age': age, 'bmi': bmi, 'smoker': smoker,
            'medical_history_score': medical_history_score,
            'pre_existing_conditions': pre_existing_conditions,
            'risk_score': risk
        })

        X = df[['age', 'bmi', 'smoker', 'medical_history_score', 'pre_existing_conditions']]
        y = df['risk_score']

        model = RandomForestRegressor(n_estimators=100, random_state=42)
        model.fit(X, y)

        # Save the retrained model
        with open(model_path, 'wb') as f:
            pickle.dump(model, f)
        print(f"Model retrained and saved to {model_path}")
    except Exception as e2:
        print(f"Failed to retrain model: {e2}")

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

@app.route('/predict-profitability', methods=['POST'])
def predict_profitability():
    if model is None:
        return jsonify({'error': 'Risk model not loaded'}), 500

    try:
        data = request.json

        age = float(data.get('age', 30))
        bmi = float(data.get('bmi', 22.0))
        smoker = int(data.get('smoker', 0))
        annual_premium = float(data.get('annualPremium', 1200))
        past_claims_total = float(data.get('pastClaimsTotal', 0))
        past_claims_count = int(data.get('pastClaimsCount', 0))
        children = int(data.get('children', 0))
        chronic_conditions = data.get('chronicConditions', [])

        input_df = pd.DataFrame([{
            'age': age,
            'bmi': bmi,
            'smoker': smoker,
            'medical_history_score': 0.8 if not chronic_conditions else 0.5,
            'pre_existing_conditions': len(chronic_conditions)
        }])

        predicted_cost = float(model.predict(input_df)[0])
        predicted_cost = max(0, predicted_cost)

        if data.get('region'):
            region_multipliers = {'northeast': 1.1, 'northwest': 1.05, 'southeast': 1.15, 'southwest': 0.95}
            region = data.get('region', '').lower()
            predicted_cost *= region_multipliers.get(region, 1.0)

        if smoker:
            predicted_cost *= 1.5
        if children > 0:
            predicted_cost *= (1 + (children * 0.1))

        expected_profit = annual_premium - predicted_cost
        margin = (expected_profit / annual_premium * 100) if annual_premium > 0 else 0

        risk_score = min(100, max(0, predicted_cost / annual_premium * 50))

        if risk_score < 30:
            risk_category = 'LOW'
        elif risk_score < 60:
            risk_category = 'MEDIUM'
        else:
            risk_category = 'HIGH'

        if expected_profit > 0:
            profitability = 'PROFIT'
        elif expected_profit < 0:
            profitability = 'LOSS'
        else:
            profitability = 'BREAKEVEN'

        positive_factors = []
        negative_factors = []

        if not smoker:
            positive_factors.append('Non-smoker')
        else:
            negative_factors.append('Smoker - higher health risk')

        if age < 40:
            positive_factors.append('Young age')
        elif age > 60:
            negative_factors.append('Higher age-related risks')

        if bmi < 25:
            positive_factors.append('Healthy BMI')
        elif bmi > 30:
            negative_factors.append('High BMI - obesity risk')

        if past_claims_count == 0:
            positive_factors.append('No previous claims')
        else:
            negative_factors.append(f'{past_claims_count} previous claims')

        if not chronic_conditions:
            positive_factors.append('No chronic conditions')
        else:
            negative_factors.append(f'{len(chronic_conditions)} chronic conditions')

        recommendations = []
        if profitability == 'LOSS':
            recommendations.append('Consider premium adjustment')
            recommendations.append('Review patient coverage limits')
        elif profitability == 'BREAKEVEN':
            recommendations.append('Monitor claim patterns')
            recommendations.append('Consider preventative care programs')
        else:
            recommendations.append('Maintain current coverage')
            recommendations.append('Offer preventive care incentives')

        return jsonify({
            'patientId': data.get('patientId', ''),
            'predictedAnnualCost': round(predicted_cost, 2),
            'riskScore': round(risk_score, 2),
            'riskCategory': risk_category,
            'profitability': profitability,
            'confidence': round(85 + (10 if not chronic_conditions else -10), 2),
            'expectedProfit': round(expected_profit, 2),
            'expectedMargin': round(margin, 2),
            'factors': {
                'positive': positive_factors,
                'negative': negative_factors
            },
            'recommendations': recommendations
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400

@app.route('/send-sms', methods=['POST'])
def send_sms():
    try:
        from twilio.rest import Client

        data = request.json
        phone = data.get('phone', '')
        message = data.get('message', '')
        account_sid = data.get('account_sid', '')
        auth_token = data.get('auth_token', '')
        twilio_phone = data.get('twilio_phone', '')

        if not all([phone, message, account_sid, auth_token, twilio_phone]):
            return jsonify({'error': 'Missing required parameters'}), 400

        client = Client(account_sid, auth_token)
        twilio_message = client.messages.create(
            body=message,
            from_=twilio_phone,
            to=phone
        )

        return jsonify({
            'success': True,
            'message_sid': twilio_message.sid
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400

@app.route('/send-refund-notification', methods=['POST'])
def send_refund_notification():
    try:
        from twilio.rest import Client

        data = request.json
        phone = data.get('phone', '')
        amount = data.get('amount', 0)
        patient_name = data.get('patient_name', 'Patient')
        account_sid = data.get('account_sid', '')
        auth_token = data.get('auth_token', '')
        twilio_phone = data.get('twilio_phone', '')

        if not all([phone, account_sid, auth_token, twilio_phone]):
            return jsonify({'error': 'Twilio credentials required'}), 400

        message = f"Hello {patient_name}, your insurance refund of {amount} TND has been processed successfully. Thank you for choosing MedFlow!"

        client = Client(account_sid, auth_token)
        twilio_message = client.messages.create(
            body=message,
            from_=twilio_phone,
            to=phone
        )

        return jsonify({
            'success': True,
            'message_sid': twilio_message.sid,
            'message': message
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400

# ==========================================
# SALARY-BASED PREMIUM & PROFIT CALCULATION
# ==========================================

@app.route('/calculate-premium-from-salary', methods=['POST'])
def calculate_premium_from_salary():
    try:
        data = request.json
        monthly_gross = float(data.get('monthlyGrossSalary', 0))
        insurance_percentage = float(data.get('insurancePercentage', 0.10))
        coverage_type = data.get('coverageType', 'standard')

        if monthly_gross <= 0:
            return jsonify({'error': 'Invalid salary'}), 400

        # Coverage type multipliers
        coverage_multipliers = {
            'basic': 0.05,
            'standard': 0.10,
            'premium': 0.15,
            'vip': 0.20
        }

        percentage = insurance_percentage or coverage_multipliers.get(coverage_type, 0.10)
        monthly_premium = monthly_gross * percentage
        annual_premium = monthly_premium * 12

        return jsonify({
            'monthlyGrossSalary': monthly_gross,
            'annualGrossSalary': monthly_gross * 12,
            'insurancePercentage': percentage * 100,
            'monthlyPremium': round(monthly_premium, 2),
            'annualPremium': round(annual_premium, 2),
            'coverageType': coverage_type,
            'calculation': f'{percentage*100}% of gross salary (common in Tunisian employee insurance)'
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400


@app.route('/calculate-insurance-profit', methods=['POST'])
def calculate_insurance_profit():
    try:
        data = request.json

        monthly_gross = float(data.get('monthlyGrossSalary', 0))
        insurance_percentage = float(data.get('insurancePercentage', 0.10))
        claims_amount = float(data.get('claimsAmount', 0))
        claims_count = int(data.get('claimsCount', 0))
        coverage_years = int(data.get('coverageYears', 1))

        # Calculate premium
        annual_premium = monthly_gross * 12 * insurance_percentage

        # Calculate profit
        annual_profit = annual_premium - claims_amount
        profit_margin = (annual_profit / annual_premium * 100) if annual_premium > 0 else 0

        # Determine classification
        if profit_margin > 30:
            classification = 'EXCELLENT'
        elif profit_margin > 15:
            classification = 'GOOD'
        elif profit_margin > 0:
            classification = 'BREAKEVEN'
        else:
            classification = 'LOSS'

        # Projected lifetime value
        lifetime_profit = annual_profit * min(coverage_years, 10)
        projected_profit_per_year = annual_profit

        return jsonify({
            'annualPremium': round(annual_premium, 2),
            'annualClaims': round(claims_amount, 2),
            'annualProfit': round(annual_profit, 2),
            'profitMargin': round(profit_margin, 1),
            'classification': classification,
            'lifetimeValue': round(lifetime_profit, 2),
            'details': {
                'monthlyGross': monthly_gross,
                'insurancePercentage': insurance_percentage * 100,
                'totalClaims': claims_count,
                'averageClaimAmount': round(claims_amount / max(1, claims_count), 2) if claims_count > 0 else 0
            },
            'recommendations': get_profit_recommendations(classification, profit_margin, claims_count)
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400


def get_profit_recommendations(classification, profit_margin, claims_count):
    recommendations = []

    if classification == 'LOSS':
        recommendations.append('CRITICAL: Review premium pricing - currently losing money')
        recommendations.append('Consider increasing insurance percentage')
        recommendations.append('Implement claim limits or co-pay requirements')
    elif classification == 'BREAKEVEN':
        recommendations.append('Monitor claims closely - at breakeven point')
        recommendations.append('Consider adding wellness programs to reduce claims')
    elif classification == 'GOOD':
        recommendations.append('Healthy profit margin - maintain current structure')
        recommendations.append('Consider offering additional coverage options')
    else:
        recommendations.append('Excellent profitability - opportunity for growth')
        recommendations.append('Invest in customer retention programs')

    if claims_count > 5:
        recommendations.append('High claim frequency - recommend prevention programs')

    return recommendations


# ==========================================
# ADVANCED AI FEATURES
# ==========================================

@app.route('/fraud-detection', methods=['POST'])
def detect_fraud():
    try:
        data = request.json
        claims = data.get('claims', [])

        fraud_results = []
        for claim in claims:
            claim_id = claim.get('id', 0)
            amount = float(claim.get('amount', 0))
            date = claim.get('createdAt', '')
            care_type = claim.get('careType', '')
            frequency = int(claim.get('frequency', 1))

            fraud_score = 0
            flags = []

            # Multiple claims same day
            if frequency > 3:
                fraud_score += 30
                flags.append('Multiple claims same day')

            # Unusually high amount
            if amount > 5000:
                fraud_score += 25
                flags.append('Unusually high amount')

            # Suspicious care types
            if care_type in ['cosmetic', 'experimental', 'alternative']:
                fraud_score += 20
                flags.append('Suspicious care type')

            # Weekend/holiday claims (potential fake)
            try:
                from datetime import datetime
                claim_date = datetime.fromisoformat(date.replace('Z', '+00:00'))
                if claim_date.weekday() >= 5:
                    fraud_score += 10
                    flags.append('Weekend claim')
            except:
                pass

            # Same doctor repeatedly
            if frequency > 5:
                fraud_score += 15
                flags.append('Same provider repeatedly')

            # Determine risk level
            if fraud_score >= 50:
                risk_level = 'HIGH'
                recommendation = 'Manual review required - potential fraud'
            elif fraud_score >= 25:
                risk_level = 'MEDIUM'
                recommendation = 'Additional verification recommended'
            else:
                risk_level = 'LOW'
                recommendation = 'Approved - no fraud indicators'

            fraud_results.append({
                'claimId': claim_id,
                'fraudScore': min(100, fraud_score),
                'riskLevel': risk_level,
                'flags': flags,
                'recommendation': recommendation
            })

        return jsonify({
            'results': fraud_results,
            'highRiskCount': sum(1 for r in fraud_results if r['riskLevel'] == 'HIGH'),
            'mediumRiskCount': sum(1 for r in fraud_results if r['riskLevel'] == 'MEDIUM'),
            'lowRiskCount': sum(1 for r in fraud_results if r['riskLevel'] == 'LOW')
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400


@app.route('/dynamic-premium', methods=['POST'])
def calculate_dynamic_premium():
    try:
        data = request.json

        base_premium = float(data.get('basePremium', 2400))
        age = int(data.get('age', 30))
        bmi = float(data.get('bmi', 22))
        smoker = bool(data.get('smoker', False))
        chronic_conditions = data.get('chronicConditions', [])
        claims_history = data.get('claimsHistory', [])
        region = data.get('region', 'northeast').lower()

        # Age factor
        if age < 25:
            age_factor = 1.3
        elif age < 35:
            age_factor = 1.0
        elif age < 45:
            age_factor = 1.1
        elif age < 55:
            age_factor = 1.3
        elif age < 65:
            age_factor = 1.6
        else:
            age_factor = 2.0

        # BMI factor
        if bmi < 18.5:
            bmi_factor = 1.1
        elif bmi < 25:
            bmi_factor = 1.0
        elif bmi < 30:
            bmi_factor = 1.15
        else:
            bmi_factor = 1.4

        # Smoker factor
        smoker_factor = 1.8 if smoker else 1.0

        # Chronic conditions factor
        chronic_factor = 1.0 + (len(chronic_conditions) * 0.2)

        # Claims history factor (bonus for no claims)
        total_claims = sum(claims_history) if claims_history else 0
        if total_claims == 0:
            claims_factor = 0.85  # 15% discount for no claims
        elif total_claims < 3:
            claims_factor = 1.0
        elif total_claims < 6:
            claims_factor = 1.2
        else:
            claims_factor = 1.5

        # Region factor
        region_factors = {'northeast': 1.1, 'northwest': 1.05, 'southeast': 1.15, 'southwest': 0.95}
        region_factor = region_factors.get(region, 1.0)

        # Calculate final premium
        adjusted_premium = (base_premium * age_factor * bmi_factor * smoker_factor *
                          chronic_factor * claims_factor * region_factor)

        # Calculate savings/surcharge
        premium_diff = adjusted_premium - base_premium
        if premium_diff > 0:
            adjustment_type = ' surcharge'
            adjustment_pct = (premium_diff / base_premium) * 100
        else:
            adjustment_type = ' discount'
            adjustment_pct = abs((premium_diff / base_premium) * 100)

        return jsonify({
            'basePremium': base_premium,
            'calculatedPremium': round(adjusted_premium, 2),
            'adjustment': round(premium_diff, 2),
            'adjustmentPercentage': round(adjustment_pct, 1),
            'adjustmentType': adjustment_type.strip(),
            'factors': {
                'age': {'factor': age_factor, 'description': f'Age group: {age}'},
                'bmi': {'factor': bmi_factor, 'description': f'BMI: {bmi}'},
                'smoker': {'factor': smoker_factor, 'description': 'Smoker' if smoker else 'Non-smoker'},
                'chronic': {'factor': chronic_factor, 'conditions': chronic_conditions},
                'claims': {'factor': claims_factor, 'totalClaims': total_claims},
                'region': {'factor': region_factor, 'region': region}
            },
            'recommendation': 'Premium adjusted based on risk profile' if premium_diff != 0 else 'Standard premium - no adjustments'
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400


@app.route('/customer-lifetime-value', methods=['POST'])
def calculate_clv():
    try:
        data = request.json

        age = int(data.get('age', 30))
        annual_premium = float(data.get('annualPremium', 2400))
        coverage_years = int(data.get('coverageYears', 1))
        claims_history = data.get('claimsHistory', [])
        churn_risk = float(data.get('churnRisk', 0.3))

        # Life expectancy estimate (assume 80 years)
        remaining_years = max(1, 80 - age)

        # Average claims per year
        avg_claims_per_year = sum(claims_history) / max(1, len(claims_history)) if claims_history else 0

        # Calculate expected profit per year
        expected_claims_cost = annual_premium * (0.3 + (avg_claims_per_year * 0.1))
        annual_profit = annual_premium - expected_claims_cost

        # Churn adjustment
        retention_rate = 1 - churn_risk

        # Calculate CLV with discount factor
        discount_rate = 0.05  # 5% discount rate
        clv = 0

        for year in range(1, min(coverage_years + 1, remaining_years + 1)):
            year_profit = annual_profit * retention_rate
            discounted_profit = year_profit / ((1 + discount_rate) ** year)
            clv += discounted_profit

        # Customer value classification
        if clv > 10000:
            value_class = 'PLATINUM'
        elif clv > 5000:
            value_class = 'GOLD'
        elif clv > 2000:
            value_class = 'SILVER'
        else:
            value_class = 'BRONZE'

        # Recommendations based on CLV
        if value_class in ['PLATINUM', 'GOLD']:
            recommendations = [
                'Offer loyalty rewards and exclusive benefits',
                'Provide personalized wellness programs',
                'Consider dedicated account manager'
            ]
        elif value_class == 'SILVER':
            recommendations = [
                'Engage with targeted health programs',
                'Offer annual discount for long-term commitment',
                'Regular check-ins to maintain relationship'
            ]
        else:
            recommendations = [
                'Review pricing to improve profitability',
                'Offer family/multi-policy discounts',
                'Monitor closely for churn indicators'
            ]

        return jsonify({
            'patientId': data.get('patientId', ''),
            'customerLifetimeValue': round(clv, 2),
            'valueClass': value_class,
            'annualProfit': round(annual_profit, 2),
            'expectedRetentionYears': round(remaining_years * retention_rate, 1),
            'churnRisk': round(churn_risk * 100, 1),
            'totalRevenue': round(annual_premium * min(coverage_years, remaining_years), 2),
            'totalClaimsCost': round(expected_claims_cost * min(coverage_years, remaining_years), 2),
            'recommendations': recommendations
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400


@app.route('/risk-pooling', methods=['POST'])
def analyze_risk_pool():
    try:
        data = request.json
        patients = data.get('patients', [])

        if not patients:
            return jsonify({'error': 'No patients provided'}), 400

        pools = {
            'LOW_RISK': [],
            'MEDIUM_RISK': [],
            'HIGH_RISK': []
        }

        pool_stats = {
            'LOW_RISK': {'count': 0, 'totalPremium': 0, 'totalClaims': 0, 'avgRiskScore': 0},
            'MEDIUM_RISK': {'count': 0, 'totalPremium': 0, 'totalClaims': 0, 'avgRiskScore': 0},
            'HIGH_RISK': {'count': 0, 'totalPremium': 0, 'totalClaims': 0, 'avgRiskScore': 0}
        }

        for patient in patients:
            age = int(patient.get('age', 30))
            bmi = float(patient.get('bmi', 22))
            smoker = bool(patient.get('smoker', False))
            chronic = len(patient.get('chronicConditions', []))
            annual_premium = float(patient.get('annualPremium', 2400))
            total_claims = float(patient.get('totalClaims', 0))

            # Calculate risk score
            risk_score = 0
            if age > 60: risk_score += 25
            elif age > 45: risk_score += 15
            if bmi > 30: risk_score += 20
            elif bmi > 25: risk_score += 10
            if smoker: risk_score += 25
            risk_score += chronic * 15

            # Classify into pools
            if risk_score < 25:
                pool = 'LOW_RISK'
            elif risk_score < 50:
                pool = 'MEDIUM_RISK'
            else:
                pool = 'HIGH_RISK'

            pools[pool].append({
                'patientId': patient.get('patientId', ''),
                'patientName': patient.get('patientName', ''),
                'riskScore': risk_score,
                'annualPremium': annual_premium,
                'totalClaims': total_claims,
                'profitMargin': annual_premium - total_claims
            })

            pool_stats[pool]['count'] += 1
            pool_stats[pool]['totalPremium'] += annual_premium
            pool_stats[pool]['totalClaims'] += total_claims
            pool_stats[pool]['avgRiskScore'] += risk_score

        # Calculate averages
        for pool in pool_stats:
            if pool_stats[pool]['count'] > 0:
                pool_stats[pool]['avgRiskScore'] = pool_stats[pool]['avgRiskScore'] / pool_stats[pool]['count']
                pool_stats[pool]['totalPremium'] = round(pool_stats[pool]['totalPremium'], 2)
                pool_stats[pool]['totalClaims'] = round(pool_stats[pool]['totalClaims'], 2)
                pool_stats[pool]['profitMargin'] = round(pool_stats[pool]['totalPremium'] - pool_stats[pool]['totalClaims'], 2)

        # Overall statistics
        total_patients = len(patients)
        total_premium = sum(p.get('annualPremium', 0) for p in patients)
        total_claims_all = sum(p.get('totalClaims', 0) for p in patients)

        # Reinsurance recommendation
        high_risk_ratio = pool_stats['HIGH_RISK']['count'] / max(1, total_patients)
        if high_risk_ratio > 0.3:
            reinsurance_needed = 'Recommended - High risk pool exceeds 30%'
        elif high_risk_ratio > 0.15:
            reinsurance_needed = 'Consider - Moderate risk concentration'
        else:
            reinsurance_needed = 'Not required - Risk distribution is balanced'

        return jsonify({
            'pools': pools,
            'poolStats': pool_stats,
            'overallStats': {
                'totalPatients': total_patients,
                'totalAnnualPremium': round(total_premium, 2),
                'totalAnnualClaims': round(total_claims_all, 2),
                'overallProfitMargin': round(total_premium - total_claims_all, 2),
                'averagePremiumPerPatient': round(total_premium / max(1, total_patients), 2)
            },
            'reinsuranceRecommendation': reinsurance_needed,
            'diversificationScore': 'GOOD' if (pool_stats['LOW_RISK']['count'] > pool_stats['HIGH_RISK']['count']) else 'NEEDS ATTENTION'
        })

    except Exception as e:
        return jsonify({'error': str(e)}), 400

if __name__ == '__main__':
    print("Starting Flask Risk Scoring API on port 5000...")
    app.run(host='0.0.0.0', port=5000)
