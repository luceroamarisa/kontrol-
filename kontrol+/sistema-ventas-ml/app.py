from flask import Flask, request, jsonify
import pandas as pd
import logging # <-- Import added

# --- Initialize Flask App ---
app = Flask(__name__)
# --- Configure Logger ---
# This helps see warning/error messages in the Flask console
app.logger.setLevel(logging.DEBUG)

# --- Prediction Endpoint ---
@app.route('/predict/exhaustion', methods=['POST'])
def predict_exhaustion():
    """
    Receives inventory and sales data, predicts remaining days.
    Expected JSON input format:
    {
        "inventory": [
            {"productId": "P1", "currentStock": 100},
            {"productId": "P2", "currentStock": 50}
        ],
        "salesHistory": [
            {"date": "2025-10-20", "productId": "P1", "quantity": 5},
            {"date": "2025-10-21", "productId": "P1", "quantity": 7},
            {"date": "2025-10-21", "productId": "P2", "quantity": 10},
            # ... more sales data (date can be string 'YYYY-MM-DD' or list [Y, M, D])
        ]
    }
    """
    try:
        data = request.get_json()

        if not data or 'inventory' not in data or 'salesHistory' not in data:
            return jsonify({"error": "Invalid JSON format. 'inventory' and 'salesHistory' keys are expected."}), 400

        inventory_df = pd.DataFrame(data['inventory'])
        sales_df = pd.DataFrame(data['salesHistory'])

        # --- Corrected Date Conversion ---
        try:
            # Try direct conversion (if Spring sends 'YYYY-MM-DD' string)
            sales_df['date'] = pd.to_datetime(sales_df['date'])
        except TypeError:
            # If direct fails, assume it's a list [year, month, day] and assemble it
            app.logger.warning("Date format detected as list, attempting assembly.")
            sales_df['date'] = sales_df['date'].apply(
                lambda x: pd.Timestamp(year=x[0], month=x[1], day=x[2]) if isinstance(x, list) and len(x) == 3 else pd.NaT
            )
            # Remove rows where date conversion failed
            sales_df.dropna(subset=['date'], inplace=True)
            if sales_df.empty:
                app.logger.error("Could not convert dates from salesHistory.")
                return jsonify({"error": "Invalid date format in salesHistory."}), 400
        except Exception as date_err:
            app.logger.error(f"Unexpected error during date conversion: {date_err}")
            return jsonify({"error": f"Error converting dates: {date_err}"}), 400
        # --- End of Corrected Date Conversion ---

        # --- Simple Calculation Logic (Average Sales Rate) ---
        # 1. Group sales by product and day
        daily_sales = sales_df.groupby(['productId', pd.Grouper(key='date', freq='D')])['quantity'].sum().reset_index()

        # 2. Calculate average daily sale per product
        avg_daily_sales = daily_sales.groupby('productId')['quantity'].mean().reset_index()
        avg_daily_sales.rename(columns={'quantity': 'avgDailySale'}, inplace=True)

        # 3. Join with inventory
        prediction_df = pd.merge(inventory_df, avg_daily_sales, on='productId', how='left')

        # Fill NaN (products with no sales) with 0 to avoid division by zero
        prediction_df['avgDailySale'].fillna(0, inplace=True)

        # 4. Calculate remaining days (avoiding division by zero)
        prediction_df['daysRemaining'] = prediction_df.apply(
            lambda row: row['currentStock'] / row['avgDailySale'] if row['avgDailySale'] > 0 else float('inf'),
            axis=1
        )

        # Convert results to JSON format for the response
        results = prediction_df[['productId', 'daysRemaining']].to_dict(orient='records')

        app.logger.info("Exhaustion prediction calculated successfully.") # Log success
        return jsonify(results)

    except Exception as e:
        app.logger.error(f"Error in /predict/exhaustion: {e}") # Log the error for debugging
        return jsonify({"error": "Internal server error processing prediction", "details": str(e)}), 500

# --- Entry point to run the Flask server ---
if __name__ == '__main__':
    # debug=True is useful for development (auto-reloads on changes)
    # host='0.0.0.0' allows access from Spring Boot (not just localhost)
    app.run(debug=True, host='0.0.0.0', port=5000)